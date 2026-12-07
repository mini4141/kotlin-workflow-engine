package dev.kwe.cases

import com.fasterxml.jackson.databind.ObjectMapper
import org.apache.kafka.clients.admin.NewTopic
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.stereotype.Component

const val TOPIC = "case.events"

data class CaseEvent(val caseId: Long, val step: String, val status: String, val detail: String = "")

@Configuration
class KafkaTopics {
    @Bean
    fun caseEventsTopic(): NewTopic = NewTopic(TOPIC, 1, 1.toShort())
}

@Component
class EventPublisher(private val kafka: KafkaTemplate<String, String>, private val json: ObjectMapper) {
    fun publish(event: CaseEvent) {
        kafka.send(TOPIC, event.caseId.toString(), json.writeValueAsString(event)).get()
    }
}
