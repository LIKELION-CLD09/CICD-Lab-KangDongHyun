package com.proj.part2;

import com.proj.part2.domain.DemoSeedRecord;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Profile("demo")
class DemoSeedHistory {
    private final EntityManager entityManager;

    DemoSeedHistory(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public boolean claim(String seedName) {
        // The seed record may not exist yet. All runners lock the same existing
        // demo admin row before their first read and hold it until seed commit.
        entityManager.createQuery("select u from UserAccount u where u.email = :email",
                com.proj.part2.domain.UserAccount.class)
            .setParameter("email", DemoAccountSeed.ADMIN_EMAIL)
            .setLockMode(LockModeType.PESSIMISTIC_WRITE)
            .getSingleResult();

        if (entityManager.find(DemoSeedRecord.class, seedName) != null) return false;
        entityManager.persist(new DemoSeedRecord(seedName));
        return true;
    }
}
