package com.proj.part2.domain;

import com.proj.part2.dto.ResourceDto.*;
import jakarta.persistence.*;
import lombok.Getter;
import org.hibernate.annotations.SecondaryRow;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "resources")
@SecondaryTable(name = "meeting_room_details", pkJoinColumns = @PrimaryKeyJoinColumn(name = "resource_id"))
@SecondaryTable(name = "equipment_details", pkJoinColumns = @PrimaryKeyJoinColumn(name = "resource_id"))
@SecondaryRow(table = "meeting_room_details", optional = true)
@SecondaryRow(table = "equipment_details", optional = true)
@Getter
public class SharedResource {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String location;
    @Column(columnDefinition = "text")
    private String description;
    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
    private Type type;
    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
    private Status status;
    private boolean active = true;

    @Column(table = "meeting_room_details")
    private Integer capacity;
    @Column(table = "meeting_room_details", columnDefinition = "text")
    @Convert(converter = AmenitiesConverter.class)
    private List<String> amenities;
    @Column(table = "equipment_details")
    private String category;
    @Column(table = "equipment_details")
    private String modelName;
    @Column(table = "equipment_details")
    private String managementNumber;

    protected SharedResource() {}

    public SharedResource(Create input) {
        type = input.type();
        status = Objects.requireNonNullElse(input.status(), Status.AVAILABLE);
        edit(new Edit(input.name(), input.description(), input.location(), input.meetingRoom(), input.equipment()));
    }

    public void edit(Edit input) {
        name = input.name();
        location = input.location();
        description = input.description();
        if (type == Type.MEETING_ROOM) {
            capacity = input.meetingRoom().capacity();
            amenities = List.copyOf(input.meetingRoom().amenities());
        } else {
            category = input.equipment().category();
            modelName = input.equipment().modelName();
            managementNumber = input.equipment().managementNumber();
        }
    }

    public void changeStatus(Status status) { this.status = status; }
    public void deactivate() { active = false; }
}