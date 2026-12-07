package dev.kwe.cases

import com.sun.net.httpserver.HttpServer
import org.apache.kafka.clients.consumer.ConsumerConfig
import org.apache.kafka.clients.consumer.KafkaConsumer
import org.apache.kafka.common.serialization.StringDeserializer
import org.awaitility.Awaitility.await
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.core.ParameterizedTypeReference
import org.springframework.http.HttpEntity
import org.springframework.http.HttpMethod
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.containers.GenericContainer
import org.testcontainers.containers.MySQLContainer
import org.testcontainers.containers.Network
import org.testcontainers.containers.wait.strategy.Wait
import org.testcontainers.kafka.KafkaContainer
import org.testcontainers.utility.DockerImageName
import java.math.BigDecimal
import java.net.InetSocketAddress
import java.time.Duration
import java.util.Properties
import java.util.UUID

/**
 * One workflow end-to-end test against real MySQL, Redis, Kafka and Zeebe (Testcontainers):
 * submit -> risk check -> approval, MySQL rows, Kafka events and the Redis cache hit.
 */
@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CaseFlowIT {

    companion object {
        private val mysql = MySQLContainer("mysql:8.4").withDatabaseName("kwe")
        private val redis = GenericContainer(DockerImageName.parse("redis:7.4-alpine")).withExposedPorts(6379)
        private val kafka = KafkaContainer("apache/kafka:3.9.1")
        private val network = Network.newNetwork()
        private val elastic = GenericContainer(DockerImageName.parse("docker.elastic.co/elasticsearch/elasticsearch:8.19.0"))
            .withNetwork(network).withNetworkAliases("elasticsearch").withExposedPorts(9200)
            .withEnv("discovery.type", "single-node")
            .withEnv("xpack.security.enabled", "false")
            .withEnv("ES_JAVA_OPTS", "-Xms512m -Xmx512m")
            .waitingFor(Wait.forHttp("/_cluster/health").forPort(9200).withStartupTimeout(Duration.ofMinutes(3)))
        private val zeebe = GenericContainer(DockerImageName.parse("camunda/camunda:8.8.49"))
            .withNetwork(network)
            .withExposedPorts(26500, 8080, 9600)
            .withEnv("CAMUNDA_SECURITY_AUTHENTICATION_UNPROTECTEDAPI", "true")
            .withEnv("CAMUNDA_SECURITY_AUTHORIZATIONS_ENABLED", "false")
            .withEnv("CAMUNDA_DATA_SECONDARYSTORAGE_TYPE", "elasticsearch")
            .withEnv("CAMUNDA_DATA_SECONDARYSTORAGE_ELASTICSEARCH_URL", "http://elasticsearch:9200")
            .withEnv("JAVA_TOOL_OPTIONS", "-Xms512m -Xmx1024m")
            .waitingFor(Wait.forHttp("/actuator/health/readiness").forPort(9600).withStartupTimeout(Duration.ofMinutes(4)))

        // The risk stub is a tiny in-process HTTP server with a canned answer.
        private val risk: HttpServer = HttpServer.create(InetSocketAddress(0), 0).apply {
            createContext("/score") { ex ->
                val body = """{"score":710}""".toByteArray()
                ex.responseHeaders.add("Content-Type", "application/json")
                ex.sendResponseHeaders(200, body.size.toLong())
                ex.responseBody.use { it.write(body) }
            }
            start()
        }

        init {
            listOf(mysql, redis, kafka, elastic, zeebe).forEach { it.start() }
        }

        @JvmStatic
        @DynamicPropertySource
        fun props(r: DynamicPropertyRegistry) {
            r.add("spring.datasource.url") { mysql.jdbcUrl }
            r.add("spring.datasource.username") { mysql.username }
            r.add("spring.datasource.password") { mysql.password }
            r.add("spring.data.redis.host") { redis.host }
            r.add("spring.data.redis.port") { redis.getMappedPort(6379) }
            r.add("spring.kafka.bootstrap-servers") { kafka.bootstrapServers }
            r.add("camunda.client.grpc-address") { "http://${zeebe.host}:${zeebe.getMappedPort(26500)}" }
            r.add("camunda.client.rest-address") { "http://${zeebe.host}:${zeebe.getMappedPort(8080)}" }
            r.add("kwe.risk.url") { "http://localhost:${risk.address.port}" }
        }

        @JvmStatic
        @AfterAll
        fun stop() {
            risk.stop(0)
        }
    }

    @LocalServerPort
    private var port = 0

    @Autowired
    private lateinit var rest: TestRestTemplate

    private val listType = object : ParameterizedTypeReference<List<CaseView>>() {}

    @Test
    fun `a case moves through submit, risk check and approve`() {
        val created = rest.postForObject("http://localhost:$port/cases", CaseRequest("Alice", BigDecimal("12000")), CaseView::class.java)!!
        val id = created.id

        await().atMost(Duration.ofSeconds(60)).until { fetch(id).status == OPEN_STATUS }
        assertEquals(710, fetch(id).riskScore)

        // The open list is cached: the first call misses, the second one hits.
        val miss = rest.exchange("http://localhost:$port/cases?open=true", HttpMethod.GET, null, listType)
        val hit = rest.exchange("http://localhost:$port/cases?open=true", HttpMethod.GET, null, listType)
        assertEquals("MISS", miss.headers.getFirst("X-Cache"))
        assertEquals("HIT", hit.headers.getFirst("X-Cache"))

        rest.postForEntity("http://localhost:$port/cases/$id/decision", HttpEntity(Decision(true)), Void::class.java)
        await().atMost(Duration.ofSeconds(60)).until { fetch(id).status == "APPROVED" }

        // Every step has a MySQL row and a Kafka event.
        assertEquals(listOf("Submit", "Risk check", "Approve"), fetch(id).steps.map { it.step })
        assertEquals(listOf("Submit", "Risk check", "Approve"), consumeSteps(id))
    }

    private fun fetch(id: Long) = rest.getForObject("http://localhost:$port/cases/$id", CaseView::class.java)!!

    private fun consumeSteps(id: Long): List<String> {
        val props = Properties().apply {
            put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.bootstrapServers)
            put(ConsumerConfig.GROUP_ID_CONFIG, "it-" + UUID.randomUUID())
            put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest")
            put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer::class.java.name)
            put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer::class.java.name)
        }
        KafkaConsumer<String, String>(props).use { consumer ->
            consumer.subscribe(listOf(TOPIC))
            val steps = mutableListOf<String>()
            val deadline = System.currentTimeMillis() + 30_000
            while (steps.size < 3 && System.currentTimeMillis() < deadline) {
                consumer.poll(Duration.ofSeconds(1)).filter { it.key() == id.toString() }.forEach {
                    steps += Regex("\"step\":\"([^\"]+)\"").find(it.value())!!.groupValues[1]
                }
            }
            return steps
        }
    }
}
