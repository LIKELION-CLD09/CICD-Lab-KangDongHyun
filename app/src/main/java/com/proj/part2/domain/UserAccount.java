package com.proj.part2.domain;

import jakarta.persistence.*;
import lombok.Getter;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Entity
@Table(name = "users")
@Getter
public class UserAccount {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String email;
    private String passwordHash;
    private String name;
    private String role;
    private LocalDateTime createdAt;

    protected UserAccount() {}

    public UserAccount(String email, String passwordHash, String name, String role) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.name = name;
        this.role = role;
        this.createdAt = LocalDateTime.now(ZoneId.of("Asia/Seoul"));
    }
}