package dev.kwe.cases

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant

@Entity
@Table(name = "cases")
class CaseEntity(
    @Column(nullable = false) var applicant: String = "",
    @Column(nullable = false) var amount: BigDecimal = BigDecimal.ZERO,
    @Column(nullable = false) var status: String = "SUBMITTED",
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.now(),
    @Column(name = "risk_score") var riskScore: Int? = null,
    @Column(name = "instance_key") var instanceKey: Long? = null,
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,
)

@Entity
@Table(name = "case_events")
class CaseEventEntity(
    @Column(name = "case_id", nullable = false) var caseId: Long = 0,
    @Column(nullable = false) var step: String = "",
    @Column(name = "at", nullable = false) var at: Instant = Instant.now(),
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,
)

interface CaseRepository : JpaRepository<CaseEntity, Long> {
    fun findAllByOrderByIdDesc(): List<CaseEntity>
    fun findAllByStatusOrderByIdDesc(status: String): List<CaseEntity>

    // Targeted updates: the submit call and the job workers touch the same row at the same time.
    @Transactional
    @Modifying
    @Query("update CaseEntity c set c.instanceKey = :key where c.id = :id")
    fun setInstanceKey(@Param("id") id: Long, @Param("key") key: Long): Int

    @Transactional
    @Modifying
    @Query("update CaseEntity c set c.status = :status, c.riskScore = coalesce(:risk, c.riskScore) where c.id = :id")
    fun setStatus(@Param("id") id: Long, @Param("status") status: String, @Param("risk") risk: Int?): Int
}

interface CaseEventRepository : JpaRepository<CaseEventEntity, Long> {
    fun findAllByCaseIdOrderById(caseId: Long): List<CaseEventEntity>
}
