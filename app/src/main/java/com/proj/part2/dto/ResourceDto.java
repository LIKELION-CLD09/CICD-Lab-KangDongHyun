package com.proj.part2.dto;

import jakarta.validation.constraints.*;
import jakarta.validation.Valid;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonInclude;

public final class ResourceDto {
    private ResourceDto() {}
    public enum Type { MEETING_ROOM, EQUIPMENT }
    public enum Status { AVAILABLE, MAINTENANCE, UNAVAILABLE }
    public record Room(@NotNull @Positive Integer capacity, @NotNull List<@NotBlank String> amenities) {}
    public record Equipment(@NotBlank @Size(max=50) String category, @NotBlank @Size(max=100) String modelName,
                     @NotBlank @Size(max=100) String managementNumber) {}
    public record Create(@NotBlank @Size(max=100) String name,@NotNull Type type,@NotNull String description,
                  @NotBlank @Size(max=100) String location,Status status,@Valid Room meetingRoom,@Valid Equipment equipment) {}
    public record Edit(@NotBlank @Size(max=100) String name,@NotNull String description,@NotBlank @Size(max=100) String location,
                @Valid Room meetingRoom,@Valid Equipment equipment) {}
    public record Change(@NotNull Status status) {}
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Detail(long id,String name,Type type,String description,String location,Status status,boolean active,Room meetingRoom,Equipment equipment) {}
}
