package com.proj.part2.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "demo_seed_history")
public class DemoSeedRecord {
    @Id
    @Column(name = "seed_name", length = 100)
    private String seedName;

    protected DemoSeedRecord() {}

    public DemoSeedRecord(String seedName) {
        this.seedName = seedName;
    }
}
