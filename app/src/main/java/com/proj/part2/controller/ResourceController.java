package com.proj.part2.controller;

import com.proj.part2.dto.ResourceDto.*;
import com.proj.part2.service.ResourceService;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api")
public class ResourceController {
    private final ResourceService service;

    public ResourceController(ResourceService service) {
        this.service = service;
    }
    @GetMapping("/resources/{id}") Detail detail(@PathVariable long id) {
        return service.detail(id);
    }

    @GetMapping("/resources") Map<String,Object> list(@RequestParam(required=false) Type type,@RequestParam(required=false) Status status,
            @RequestParam(required=false) Integer minCapacity,@RequestParam(defaultValue="") String keyword,
            @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="10") int size) {
        return service.list(type,status,minCapacity,keyword,page,size);
    }

    @PostMapping("/admin/resources") @ResponseStatus(HttpStatus.CREATED)
    Detail create(@Valid @RequestBody Create data) {
        return service.create(data);
    }

    @PutMapping("/admin/resources/{id}") Detail edit(@PathVariable long id,@Valid @RequestBody Edit data) {
        return service.edit(id,data);
    }

    @PatchMapping("/admin/resources/{id}/status") Detail status(@PathVariable long id,@Valid @RequestBody Change data) {
        return service.status(id,data);
    }

    @DeleteMapping("/admin/resources/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    void deactivate(@PathVariable long id) {
        service.deactivate(id);
    }

}
