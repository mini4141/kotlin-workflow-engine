package dev.kwe.cases

import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component
import software.amazon.awssdk.core.sync.RequestBody
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.model.PutObjectRequest

/** Writes every finished case to S3 as JSON. Only active when `kwe.archive.bucket` is set (cloud). */
@Component
@ConditionalOnProperty("kwe.archive.bucket")
class CaseArchive(@Value("\${kwe.archive.bucket}") private val bucket: String, private val json: ObjectMapper) {
    private val s3 = S3Client.create()

    fun archive(case: CaseView) {
        s3.putObject(
            PutObjectRequest.builder().bucket(bucket).key("cases/${case.id}.json").contentType("application/json").build(),
            RequestBody.fromString(json.writeValueAsString(case)),
        )
    }
}
