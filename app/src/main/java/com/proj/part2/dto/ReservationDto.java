package com.proj.part2.dto;

import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;
import java.util.Map;

public final class ReservationDto {
    private ReservationDto() {}
    public record Request(@NotNull @Positive Long resourceId,@NotNull OffsetDateTime startAt,@NotNull OffsetDateTime endAt,
                   @NotBlank @Size(max=500) String purpose) {}
    public enum Status { PENDING, APPROVED, REJECTED, CANCELED, COMPLETED, NO_SHOW }
    public record Rejection(@NotBlank @Size(max=500) String reason) {}
    public record Resource(long id,String name,String type,String status,boolean active) {}
    public record Detail(long id,Map<String,Object> user,Resource resource,OffsetDateTime startAt,OffsetDateTime endAt,
                  String purpose,String status,String rejectionReason,boolean overdue,OffsetDateTime createdAt,OffsetDateTime updatedAt) {}

}
