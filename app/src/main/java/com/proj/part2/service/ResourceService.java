package com.proj.part2.service;

import java.sql.SQLException;
import com.proj.part2.dto.ResourceDto.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import com.proj.part2.repository.ResourceRepository;
import java.util.Map;
import com.proj.part2.domain.SharedResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.*;

@Service
@Transactional
public class ResourceService {
    private final ResourceRepository resources;

    public ResourceService(ResourceRepository resources) {
        this.resources = resources;
    }
    @Transactional(readOnly = true)
    public Detail detail(long id) {
        return view(resources.findByIdAndActiveTrue(id).orElseThrow(this::missing));
    }

    private Detail view(SharedResource r) {
        Room room = r.getType() == Type.MEETING_ROOM ? new Room(r.getCapacity(), r.getAmenities()) : null;
        Equipment equipment = r.getType() == Type.EQUIPMENT ?
            new Equipment(r.getCategory(), r.getModelName(), r.getManagementNumber()) : null;
        return new Detail(r.getId(), r.getName(), r.getType(), r.getDescription(), r.getLocation(),
            r.getStatus(), r.isActive(), room, equipment);
    }

    private ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND");
    }

    @Transactional(readOnly = true)
    public Map<String,Object> list(Type type, Status status, Integer minCapacity, String keyword, int page, int size) {
        if(page<0 || size<1 || size>100 || minCapacity!=null && (minCapacity<0 || type==Type.EQUIPMENT)) throw invalid();
        var result = resources.search(type, status, minCapacity, keyword, PageRequest.of(page, size, Sort.by("id")));
        return Map.of("content", result.map(this::view).getContent(), "page", page, "size", size,
            "totalElements", result.getTotalElements(), "totalPages", result.getTotalPages());
    }
    static ResponseStatusException invalid() { return new ResponseStatusException(HttpStatus.BAD_REQUEST,"VALIDATION_ERROR"); }
    private void validateDetails(Type type, Room room, Equipment equipment) {
        if ((room!=null)!=(type==Type.MEETING_ROOM) || (equipment!=null)!=(type==Type.EQUIPMENT)) throw invalid();
    }
    public Detail create(Create data) {
        validateDetails(data.type(),data.meetingRoom(),data.equipment());
        return persist(new SharedResource(data));
    }

    private Detail persist(SharedResource resource) {
        try {
            return view(resources.saveAndFlush(resource));
        } catch (DataIntegrityViolationException e) {
            if (resource.getType() == Type.EQUIPMENT && e.getMostSpecificCause() instanceof SQLException sql
                    && ("23505".equals(sql.getSQLState()) || sql.getErrorCode() == 1062)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "MANAGEMENT_NUMBER_DUPLICATED");
            }
            throw e;
        }
    }

    private SharedResource locked(long id) {
        resources.lockId(id).orElseThrow(this::missing);
        return resources.findById(id).orElseThrow(this::missing);
    }

    private SharedResource editable(long id) {
        var resource = locked(id);
        if (!resource.isActive()) throw new ResponseStatusException(HttpStatus.CONFLICT, "RESOURCE_UNAVAILABLE");
        return resource;
    }

    public Detail edit(long id, Edit data) {
        var resource = editable(id);
        validateDetails(resource.getType(), data.meetingRoom(), data.equipment());
        resource.edit(data);
        return persist(resource);
    }

    public Detail status(long id, Change data) {
        var resource = editable(id);
        resource.changeStatus(data.status());
        return view(resource);
    }

    public void deactivate(long id) {
        locked(id).deactivate();
    }
}