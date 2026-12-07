package dev.kwe.cases

import io.camunda.client.CamundaClient
import org.springframework.stereotype.Service
import java.math.BigDecimal
import java.time.Duration
import java.time.Instant

const val PROCESS_ID = "case-approval"
const val OPEN_STATUS = "PENDING_APPROVAL"

data class CaseRequest(val applicant: String, val amount: BigDecimal)
data class Decision(val approved: Boolean)
data class StepView(val step: String, val at: Instant)
data class CaseView(
    val id: Long,
    val applicant: String,
    val amount: BigDecimal,
    val status: String,
    val createdAt: Instant,
    val riskScore: Int?,
    val instanceKey: Long?,
    val steps: List<StepView> = emptyList(),
)

@Service
class CaseService(
    private val cases: CaseRepository,
    private val events: CaseEventRepository,
    private val publisher: EventPublisher,
    private val cache: OpenCaseCache,
    private val camunda: CamundaClient,
) {
    fun submit(req: CaseRequest): CaseView {
        val saved = cases.save(CaseEntity(applicant = req.applicant, amount = req.amount))
        val instance = camunda.newCreateInstanceCommand()
            .bpmnProcessId(PROCESS_ID).latestVersion()
            .variables(mapOf("caseId" to saved.id, "amount" to req.amount.toDouble()))
            .send().join()
        cases.setInstanceKey(saved.id!!, instance.processInstanceKey)
        return view(cases.findById(saved.id!!).orElseThrow())
    }

    fun decide(id: Long, decision: Decision) {
        require(cases.existsById(id)) { "unknown case $id" }
        camunda.newPublishMessageCommand()
            .messageName("case-decision").correlationKey(id.toString())
            .timeToLive(Duration.ofMinutes(5))
            .variables(mapOf("approved" to decision.approved))
            .send().join()
    }

    /** Records one workflow step: status change, `case_events` row, Kafka event, cache eviction. */
    fun recordStep(id: Long, step: String, status: String, riskScore: Int? = null, detail: String = "") {
        check(cases.setStatus(id, status, riskScore) == 1) { "unknown case $id" }
        events.save(CaseEventEntity(caseId = id, step = step))
        cache.evict()
        publisher.publish(CaseEvent(id, step, status, detail))
    }

    fun list(openOnly: Boolean): Pair<List<CaseView>, Boolean> {
        if (!openOnly) return cases.findAllByOrderByIdDesc().map(::view) to false
        cache.get()?.let { return it to true }
        val fresh = cases.findAllByStatusOrderByIdDesc(OPEN_STATUS).map(::view)
        cache.put(fresh)
        return fresh to false
    }

    fun get(id: Long): CaseView? =
        cases.findById(id).map { view(it, events.findAllByCaseIdOrderById(id).map { e -> StepView(e.step, e.at) }) }.orElse(null)

    fun riskInput(id: Long): CaseEntity = cases.findById(id).orElseThrow()

    private fun view(c: CaseEntity, steps: List<StepView> = emptyList()) =
        CaseView(c.id!!, c.applicant, c.amount, c.status, c.createdAt, c.riskScore, c.instanceKey, steps)
}
