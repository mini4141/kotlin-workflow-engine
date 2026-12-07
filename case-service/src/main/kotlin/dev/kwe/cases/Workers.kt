package dev.kwe.cases

import io.camunda.client.annotation.JobWorker
import io.camunda.client.annotation.Variable
import org.springframework.beans.factory.ObjectProvider
import org.springframework.stereotype.Component

/** One job worker per BPMN service task. Each records its step in MySQL and emits a Kafka event. */
@Component
class Workers(
    private val service: CaseService,
    private val risk: RiskClient,
    private val archive: ObjectProvider<CaseArchive>,
) {

    @JobWorker(type = "case-submit")
    fun submit(@Variable caseId: Long) {
        service.recordStep(caseId, "Submit", "SUBMITTED")
    }

    @JobWorker(type = "case-risk")
    fun riskCheck(@Variable caseId: Long): Map<String, Any> {
        val c = service.riskInput(caseId)
        val score = risk.score(c.applicant, c.amount)
        service.recordStep(caseId, "Risk check", OPEN_STATUS, score, "score=$score")
        return mapOf("riskScore" to score)
    }

    @JobWorker(type = "case-approve")
    fun approve(@Variable caseId: Long, @Variable approved: Boolean) {
        service.recordStep(caseId, "Approve", if (approved) "APPROVED" else "REJECTED")
        archive.ifAvailable { a -> service.get(caseId)?.let(a::archive) }
    }
}
