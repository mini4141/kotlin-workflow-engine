package dev.kwe.cases

import io.camunda.client.CamundaClient
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class CaseServiceTest {
    private val cases = mockk<CaseRepository>()
    private val events = mockk<CaseEventRepository>()
    private val publisher = mockk<EventPublisher>()
    private val cache = mockk<OpenCaseCache>()
    private val service = CaseService(cases, events, publisher, cache, mockk<CamundaClient>())

    @Test
    fun `recording a step updates the case, stores the step, publishes an event and evicts the cache`() {
        every { cases.setStatus(7, OPEN_STATUS, 710) } returns 1
        every { events.save(any()) } answers { firstArg() }
        every { cache.evict() } just runs
        every { publisher.publish(any()) } just runs

        service.recordStep(7, "Risk check", OPEN_STATUS, riskScore = 710)

        verify { cases.setStatus(7, OPEN_STATUS, 710) }
        verify { events.save(match { it.caseId == 7L && it.step == "Risk check" }) }
        verify { publisher.publish(CaseEvent(7, "Risk check", OPEN_STATUS, "")) }
        verify { cache.evict() }
    }

    @Test
    fun `the open list is served from the cache on the second call`() {
        var stored: List<CaseView>? = null
        every { cache.get() } answers { stored }
        every { cache.put(any()) } answers { stored = firstArg() }
        every { cases.findAllByStatusOrderByIdDesc(OPEN_STATUS) } returns
            listOf(CaseEntity(applicant = "Bob", amount = BigDecimal.ONE, status = OPEN_STATUS, id = 1))

        val first = service.list(openOnly = true)
        val second = service.list(openOnly = true)

        assertTrue(!first.second)
        assertTrue(second.second)
        verify(exactly = 1) { cases.findAllByStatusOrderByIdDesc(OPEN_STATUS) }
    }

}
