package com.proj.part2.service;

import org.springframework.data.domain.PageRequest;
import com.proj.part2.domain.ReservationEvent;
import com.proj.part2.repository.ReservationEventRepository;
import com.proj.part2.dto.ReservationDto.*;
import com.proj.part2.dto.AuthDto.Account;
import com.proj.part2.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.time.*;
import java.util.Map;
import com.proj.part2.domain.Reservation;
import com.proj.part2.repository.AccountRepository;
import com.proj.part2.repository.ResourceRepository;

@Service
public class ReservationService {
    private static final ZoneId SEOUL=ZoneId.of("Asia/Seoul");
    private final ReservationRepository reservations;

    private final ReservationEventRepository events;
    private final ResourceRepository resources;
    private final AccountRepository accounts;

    public ReservationService(ReservationRepository reservations, ResourceRepository resources, AccountRepository accounts, ReservationEventRepository events) {
        this.events = events;
        this.reservations = reservations;
        this.resources = resources;
        this.accounts = accounts;
    }
    private Reservation find(long id) {
        return reservations.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "RESERVATION_NOT_FOUND"));
    }

    private Detail view(Reservation r) {
        var asset = r.getResource();
        var resource = new Resource(asset.getId(), asset.getName(), asset.getType().name(), asset.getStatus().name(), asset.isActive());
        String reason = "REJECTED".equals(r.getStatus()) ? events.findRejectionReason(r.getId()) : null;
        boolean overdue = "APPROVED".equals(r.getStatus()) && "EQUIPMENT".equals(resource.type()) && LocalDateTime.now(SEOUL).isAfter(r.getEndAt());
        return new Detail(r.getId(), Map.of("id",r.getUser().getId(),"name",r.getUser().getName()), resource,
            offset(r.getStartAt()), offset(r.getEndAt()), r.getPurpose(), r.getStatus(), reason, overdue, offset(r.getCreatedAt()), offset(r.getUpdatedAt()));
    }

    private OffsetDateTime offset(LocalDateTime time) { return time.atZone(SEOUL).toOffsetDateTime(); }

    @Transactional(readOnly=true)
    public Detail detail(Account user, long id) {
        var r = find(id);
        if (!user.role().equals("ADMIN")) requireOwner(user, r);
        return view(r);
    }

    private void requireOwner(Account user, Reservation r) {
        if (r.getUser().getId() != user.id()) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "FORBIDDEN");
    }

    @Transactional(readOnly=true)
    public Map<String,Object> list(Long owner, Status status, OffsetDateTime from, OffsetDateTime to, Long resourceId, int page, int size) {
        if (page < 0 || size < 1 || size > 100 || resourceId != null && resourceId < 1 || from != null && to != null && !from.isBefore(to))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
        var result = reservations.search(owner, status == null ? null : status.name(), resourceId,
            from == null ? null : from.atZoneSameInstant(SEOUL).toLocalDateTime(),
            to == null ? null : to.atZoneSameInstant(SEOUL).toLocalDateTime(), PageRequest.of(page,size));
        return Map.of("content", result.map(this::view).getContent(), "page", page, "size", size,
            "totalElements", result.getTotalElements(), "totalPages", result.getTotalPages());
    }

    @Transactional
    public Detail transition(Account user, long id, Status next, String reason) {
        var r = find(id);
        if (next == Status.CANCELED) requireOwner(user,r);
        else if (!user.role().equals("ADMIN")) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "FORBIDDEN");
        String previous = r.getStatus();
        boolean allowed = switch (next) {
            case CANCELED -> previous.equals("PENDING") || previous.equals("APPROVED");
            case APPROVED, REJECTED -> previous.equals("PENDING");
            case COMPLETED, NO_SHOW -> previous.equals("APPROVED");
            default -> false;
        };
        if (!allowed) throw conflict("INVALID_STATUS_TRANSITION");
        if (next == Status.APPROVED) {
            var asset = r.getResource();
            resources.lockId(asset.getId());
            if (!asset.isActive() || !asset.getStatus().name().equals("AVAILABLE")) throw conflict("RESOURCE_UNAVAILABLE");
        }
        var now = LocalDateTime.now(SEOUL);
        boolean started = !now.isBefore(r.getStartAt());
        if (started && next == Status.CANCELED) throw conflict("CANCELLATION_CLOSED");
        if (started && next == Status.APPROVED) throw conflict("APPROVAL_CLOSED");
        if (!started && (next == Status.COMPLETED || next == Status.NO_SHOW)) throw conflict("OPERATION_TOO_EARLY");
        r.transition(next.name(), now);
        reservations.flush();
        events.save(new ReservationEvent(r, accounts.getReferenceById(user.id()), previous, reason, now));
        return view(r);
    }

    private ResponseStatusException conflict(String code) { return new ResponseStatusException(HttpStatus.CONFLICT, code); }

    @Transactional
    public Detail reserve(Account user, Request data) {
        var lockedId = resources.lockId(data.resourceId()).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND"));
        var entity = resources.findById(lockedId).orElseThrow();
        Resource resource = new Resource(entity.getId(), entity.getName(), entity.getType().name(),
            entity.getStatus().name(), entity.isActive());
        LocalDateTime start=data.startAt().atZoneSameInstant(SEOUL).toLocalDateTime();
        LocalDateTime end=data.endAt().atZoneSameInstant(SEOUL).toLocalDateTime();
        LocalDateTime now=LocalDateTime.now(SEOUL);
        if(start.isBefore(now) || !end.isAfter(start) || start.getSecond()!=0 || end.getSecond()!=0
                || start.getNano()!=0 || end.getNano()!=0 || Duration.between(start,end).compareTo(Duration.ofHours(8))>0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"INVALID_RESERVATION_TIME");
        if(!resource.active() || !resource.status().equals("AVAILABLE"))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"RESOURCE_UNAVAILABLE");
        if(reservations.overlaps(resource.id(),start,end)) throw new ResponseStatusException(HttpStatus.CONFLICT,"RESERVATION_OVERLAP");
        var actor = accounts.getReferenceById(user.id());
        var reservation = reservations.save(new Reservation(actor, entity,
            start, end, data.purpose(), now));
        events.save(new ReservationEvent(reservation, actor, null, null, now));
        var timestamp=now.atZone(SEOUL).toOffsetDateTime();
        return new Detail(reservation.getId(),Map.of("id",user.id(),"name",user.name()),resource,start.atZone(SEOUL).toOffsetDateTime(),
            end.atZone(SEOUL).toOffsetDateTime(),data.purpose(),"PENDING",null,false,timestamp,timestamp);
    }
}