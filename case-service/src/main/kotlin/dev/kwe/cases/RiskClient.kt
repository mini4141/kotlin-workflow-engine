package dev.kwe.cases

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import java.math.BigDecimal

data class RiskResponse(val score: Int = 0)

/** Calls the FastAPI risk stub. The stub returns canned scores. */
@Component
class RiskClient(@Value("\${kwe.risk.url:http://localhost:18083}") baseUrl: String) {
    private val http = RestClient.builder().baseUrl(baseUrl).build()

    fun score(applicant: String, amount: BigDecimal): Int =
        http.get().uri("/score?applicant={a}&amount={m}", applicant, amount)
            .retrieve().body(RiskResponse::class.java)?.score ?: 0
}
