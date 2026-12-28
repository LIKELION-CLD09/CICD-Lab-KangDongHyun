package com.proj.part2;

import com.proj.part2.repository.ReservationEventRepository;
import com.proj.part2.repository.ReservationRepository;
import com.proj.part2.repository.ResourceRepository;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("demo")
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:demo;MODE=MySQL",
    "spring.datasource.username=sa", "spring.datasource.password=",
    "SEED_ADMIN_PASSWORD=demo-admin", "SEED_USER1_PASSWORD=demo-first", "SEED_USER2_PASSWORD=demo-second"
})
class DemoSeedTest {
    @Autowired DemoResourceSeed resourceSeed;
    @Autowired DemoReservationSeed reservationSeed;
    @Autowired ResourceRepository resources;
    @Autowired ReservationRepository reservations;
    @Autowired ReservationEventRepository events;

    @Test
    void repeatedSeedsPreserveResourcesReservationsAndEvents() {
        assertSeedCounts();
        resourceSeed.run(null);
        reservationSeed.run(null);
        assertSeedCounts();
    }

    @Autowired DemoSeedHistory history;
    @Autowired TransactionTemplate transactions;

    @Test
    void concurrentTransactionsClaimSeedOnlyOnce() throws Exception {
        var start = new CyclicBarrier(2);
        Callable<Boolean> claim = () -> {
            start.await(10, TimeUnit.SECONDS);
            return transactions.execute(tx -> history.claim("concurrent-test"));
        };
        try (var threads = Executors.newFixedThreadPool(2)) {
            var first = threads.submit(claim);
            var second = threads.submit(claim);
            assertThat(java.util.List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS)))
                .containsExactlyInAnyOrder(true, false);
        }
    }

    @Test
    void rolledBackSeedCanBeClaimedAgain() {
        transactions.executeWithoutResult(tx -> {
            assertThat(history.claim("retry-test")).isTrue();
            tx.setRollbackOnly();
        });
        Boolean retried = transactions.execute(tx -> history.claim("retry-test"));
        assertThat(retried).isTrue();
    }

    private void assertSeedCounts() {
        assertThat(resources.count()).isEqualTo(10);
        assertThat(reservations.count()).isEqualTo(5);
        assertThat(events.count()).isEqualTo(5);
    }
}
