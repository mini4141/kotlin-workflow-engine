package dev.kwe.cases

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/cases")
class CaseController(private val service: CaseService) {

    @PostMapping
    fun create(@RequestBody req: CaseRequest): ResponseEntity<CaseView> =
        ResponseEntity.status(HttpStatus.CREATED).body(service.submit(req))

    /** `?open=true` returns the cached task list. The `X-Cache` header says HIT or MISS. */
    @GetMapping
    fun list(@RequestParam(defaultValue = "false") open: Boolean): ResponseEntity<List<CaseView>> {
        val (items, hit) = service.list(open)
        return ResponseEntity.ok().header("X-Cache", if (hit) "HIT" else "MISS").body(items)
    }

    @GetMapping("/{id}")
    fun one(@PathVariable id: Long): ResponseEntity<CaseView> =
        service.get(id)?.let { ResponseEntity.ok(it) } ?: ResponseEntity.notFound().build()

    @PostMapping("/{id}/decision")
    fun decide(@PathVariable id: Long, @RequestBody decision: Decision): ResponseEntity<Void> {
        service.decide(id, decision)
        return ResponseEntity.accepted().build()
    }
}
