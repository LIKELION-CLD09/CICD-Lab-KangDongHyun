package com.proj.part2.repository;

import com.proj.part2.domain.ReservationEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ReservationEventRepository extends JpaRepository<ReservationEvent, Long> {
    @Query("select max(e.reason) from ReservationEvent e where e.reservation.id = :reservationId and e.toStatus = 'REJECTED'")
    String findRejectionReason(long reservationId);
}
