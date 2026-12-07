package dev.kwe.cases

import io.camunda.client.annotation.Deployment
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
@Deployment(resources = ["classpath:case-approval.bpmn"])
class Application

fun main(args: Array<String>) {
    runApplication<Application>(*args)
}
