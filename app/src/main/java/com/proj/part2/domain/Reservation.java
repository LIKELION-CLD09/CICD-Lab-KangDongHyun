package com.proj.part2.domain;

import jakarta.persistence.*;
import lombok.Getter;
import java.time.LocalDateTime;

@Entity
@Table(name = "reservations")
@Getter
public class Reservation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private UserAccount user;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resource_id")
    private SharedResource resource;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private String purpose;
    private String status = "PENDING";
    @Version
    private long version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public void transition(String next, LocalDateTime now) {
        status = next;
        updatedAt = now;
    }

    protected Reservation() {}

    public Reservation(UserAccount user, SharedResource resource, LocalDateTime start, LocalDateTime end,
                       String purpose, LocalDateTime now) {
        this.user = user;
        this.resource = resource;
        startAt = start;
        endAt = end;
        this.purpose = purpose;
        createdAt = updatedAt = now;
    }
}