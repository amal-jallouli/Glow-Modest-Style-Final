package com.glowmodest.catalog.routine.controller;

import com.glowmodest.catalog.routine.dto.RoutineRequest;
import com.glowmodest.catalog.routine.dto.RoutineResponse;
import com.glowmodest.catalog.routine.service.RoutineService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/routines")
public class RoutineController {

    private final RoutineService service;

    public RoutineController(RoutineService service) {
        this.service = service;
    }

    @PostMapping
    @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.CREATED)
    public ResponseEntity<RoutineResponse> create(@Valid @RequestBody RoutineRequest request) {
        RoutineResponse response = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    public Page<RoutineResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(name = "type", required = false) String routineType,
            @PageableDefault(size = 20, sort = "title") Pageable pageable) {
        return service.search(q, routineType, pageable);
    }

    @GetMapping("/{id}")
    public RoutineResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    public RoutineResponse update(@PathVariable Long id, @Valid @RequestBody RoutineRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
