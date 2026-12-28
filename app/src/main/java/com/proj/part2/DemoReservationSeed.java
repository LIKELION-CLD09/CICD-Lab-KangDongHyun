package com.proj.part2;

import com.proj.part2.dto.AuthDto.Account;
import com.proj.part2.dto.ReservationDto.Request;
import com.proj.part2.repository.AccountRepository;
import com.proj.part2.repository.ResourceRepository;
import com.proj.part2.repository.ReservationRepository;
import com.proj.part2.service.ReservationService;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("demo")
@Order(3)
class DemoReservationSeed implements ApplicationRunner {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private final DemoSeedHistory history;
    private final ResourceRepository resources;
    private final AccountRepository accounts;
    private final ReservationRepository reservations;
    private final ReservationService service;

    DemoReservationSeed(DemoSeedHistory history, ResourceRepository resources, AccountRepository accounts,
                        ReservationRepository reservations, ReservationService service) {
        this.history = history;
        this.resources = resources;
        this.accounts = accounts;
        this.reservations = reservations;
        this.service = service;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!history.claim("reservations-v1")) return;

        var first = account("employee@liontech.test");
        var second = account("employee2@liontech.test");
        var tomorrow = LocalDate.now(SEOUL).plusDays(1);
        room(first, "새싹 회의실", "2층 201호", tomorrow, 10, "신입 직원 온보딩 면담");
        room(second, "나무 회의실", "2층 202호", tomorrow, 14, "팀 주간 업무 회의");
        room(first, "숲 회의실", "3층 301호", tomorrow.plusDays(1), 11, "협력사 화상 회의");
        equipment(second, "DEMO-EQ-001", tomorrow.plusDays(1), 9, "출장 자료 검토");
        equipment(first, "DEMO-EQ-002", tomorrow.plusDays(2), 15, "워크숍 발표");
    }

    private Account account(String email) {
        var user = accounts.findByEmail(email).orElseThrow();
        return new Account(user.getId(), email, user.getName(), user.getRole());
    }

    private void room(Account owner, String name, String location, LocalDate day, int hour, String purpose) {
        resources.lockAvailableRoom(name, location).ifPresent(id -> reserve(owner, id, day, hour, purpose));
    }

    private void equipment(Account owner, String number, LocalDate day, int hour, String purpose) {
        resources.lockAvailableEquipment(number).ifPresent(id -> reserve(owner, id, day, hour, purpose));
    }

    private void reserve(Account owner, long id, LocalDate day, int hour, String purpose) {
        var start = day.atTime(hour, 0);
        while (reservations.overlaps(id, start, start.plusHours(1))) {
            start = start.plusDays(1);
        }
        var from = start.atZone(SEOUL).toOffsetDateTime();
        service.reserve(owner, new Request(id, from, from.plusHours(1), purpose));
    }
}
