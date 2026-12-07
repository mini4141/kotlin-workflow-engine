package dev.kwe.cases

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.beans.factory.annotation.Value
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Component
import java.time.Duration

/** Caches the open-task list in Redis with a short TTL. Any status change evicts it. */
@Component
class OpenCaseCache(
    private val redis: StringRedisTemplate,
    private val json: ObjectMapper,
    @Value("\${kwe.cache.ttl-seconds:15}") private val ttlSeconds: Long,
) {
    private val key = "cases:open"

    fun get(): List<CaseView>? =
        redis.opsForValue().get(key)?.let { json.readValue(it, object : TypeReference<List<CaseView>>() {}) }

    fun put(items: List<CaseView>) {
        redis.opsForValue().set(key, json.writeValueAsString(items), Duration.ofSeconds(ttlSeconds))
    }

    fun evict() {
        redis.delete(key)
    }
}
