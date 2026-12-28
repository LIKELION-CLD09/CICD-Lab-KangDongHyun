package com.proj.part2.controller;

import java.time.OffsetDateTime;
import java.util.Map;
import com.proj.part2.dto.ReservationDto.*;
import com.proj.part2.dto.AuthDto.Account;
import com.proj.part2.service.ReservationService;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import java.net.URI;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/api")
public class ReservationController {
    private final ReservationService service;

    public ReservationController(ReservationService service) {
        this.service = service;
    }

    @GetMapping("/reservations")
    Map<String,Object> mine(@AuthenticationPrincipal(expression = "account") Account user, @RequestParam(required=false) Status status,
            @RequestParam(required=false) OffsetDateTime from, @RequestParam(required=false) OffsetDateTime to,
            @RequestParam(required=false) Long resourceId, @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="10") int size) {
        return service.list(user.id(), status, from, to, resourceId, page, size);
    }

    @GetMapping("/admin/reservations")
    Map<String,Object> all(@RequestParam(required=false) Status status,
            @RequestParam(required=false) OffsetDateTime from, @RequestParam(required=false) OffsetDateTime to,
            @RequestParam(required=false) Long resourceId, @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="10") int size) {
        return service.list(null, status, from, to, resourceId, page, size);
    }

    @PatchMapping("/reservations/{id}/cancel")
    Detail cancel(@AuthenticationPrincipal(expression = "account") Account user, @PathVariable long id) {
        return service.transition(user, id, Status.CANCELED, null);
    }

    @PatchMapping("/admin/reservations/{id}/approve")
    Detail approve(@AuthenticationPrincipal(expression = "account") Account user, @PathVariable long id) {
        return service.transition(user, id, Status.APPROVED, null);
    }

    @PatchMapping("/admin/reservations/{id}/reject")
    Detail reject(@AuthenticationPrincipal(expression = "account") Account user, @PathVariable long id, @Valid @RequestBody Rejection input) {
        return service.transition(user, id, Status.REJECTED, input.reason());
    }

    @PatchMapping("/admin/reservations/{id}/complete")
    Detail complete(@AuthenticationPrincipal(expression = "account") Account user, @PathVariable long id) {
        return service.transition(user, id, Status.COMPLETED, null);
    }

    @PatchMapping("/admin/reservations/{id}/no-show")
    Detail noshow(@AuthenticationPrincipal(expression = "account") Account user, @PathVariable long id) {
        return service.transition(user, id, Status.NO_SHOW, null);
    }

    @GetMapping("/reservations/{id}")
    Detail detail(@AuthenticationPrincipal(expression = "account") Account user, @PathVariable long id) {
        return service.detail(user, id);
    }

    @PostMapping("/reservations")
    ResponseEntity<Detail> reserve(@AuthenticationPrincipal(expression = "account") Account user,@Valid @RequestBody Request data) {
        Detail detail=service.reserve(user,data);
        return ResponseEntity.created(URI.create("/api/reservations/"+detail.id())).body(detail);
    }
}
