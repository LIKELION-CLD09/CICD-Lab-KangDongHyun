package com.proj.part2.repository;

import com.proj.part2.domain.SharedResource;
import com.proj.part2.dto.ResourceDto.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import java.util.Optional;

public interface ResourceRepository extends JpaRepository<SharedResource, Long> {
    Optional<SharedResource> findByIdAndActiveTrue(long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r.id from SharedResource r where r.id = :id")
    Optional<Long> lockId(long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select r.id from SharedResource r where r.type = MEETING_ROOM and r.active = true
        and r.status = AVAILABLE and r.name = :name and r.location = :location
        order by r.id limit 1
        """)
    Optional<Long> lockAvailableRoom(String name, String location);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select r.id from SharedResource r where r.active = true and r.status = AVAILABLE
        and r.managementNumber = :number
        """)
    Optional<Long> lockAvailableEquipment(String number);

    @Query("""
        select r from SharedResource r where r.active = true
        and (:type is null or r.type = :type)
        and (:status is null or r.status = :status)
        and (:minCapacity is null or r.capacity >= :minCapacity)
        and (:keyword = '' or locate(:keyword, r.name) > 0 or locate(:keyword, r.location) > 0)
        """)
    Page<SharedResource> search(Type type, Status status, Integer minCapacity, String keyword, Pageable pageable);
}