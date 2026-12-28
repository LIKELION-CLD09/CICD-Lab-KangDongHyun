package com.proj.part2.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.proj.part2.domain.Reservation;
import org.springframework.data.jpa.repository.*;

import java.time.LocalDateTime;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    @EntityGraph(attributePaths = {"user", "resource"})
    @Query("""
        select r from Reservation r where (:owner is null or r.user.id = :owner)
        and (:status is null or r.status = :status)
        and (:resourceId is null or r.resource.id = :resourceId)
        and (:fromTime is null or r.endAt > :fromTime)
        and (:toTime is null or r.startAt < :toTime)
        order by r.startAt desc, r.id desc
        """)
    Page<Reservation> search(Long owner, String status, Long resourceId,
        LocalDateTime fromTime, LocalDateTime toTime, Pageable pageable);

    @Query("""
        select count(r) > 0 from Reservation r where r.resource.id = :id
        and r.status in ('PENDING','APPROVED') and r.startAt < :end and r.endAt > :start
        """)
    boolean overlaps(long id, LocalDateTime start, LocalDateTime end);
}