package com.proj.part2.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "reservation_events")
public class ReservationEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reservation_id")
    private Reservation reservation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "actor_id")
    private UserAccount actor;

    @Column(length = 20)
    private String fromStatus;

    @Column(nullable = false, length = 20)
    private String toStatus;

    @Column(length = 500)
    private String reason;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected ReservationEvent() {}

    public ReservationEvent(Reservation reservation, UserAccount actor, String fromStatus,
                            String reason, LocalDateTime createdAt) {
        this.reservation = reservation;
        this.actor = actor;
        this.fromStatus = fromStatus;
        this.toStatus = reservation.getStatus();
        this.reason = reason;
        this.createdAt = createdAt;
    }
}
