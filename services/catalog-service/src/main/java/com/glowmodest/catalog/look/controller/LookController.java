package com.glowmodest.catalog.look.controller;

import com.glowmodest.catalog.look.dto.LookRequest;
import com.glowmodest.catalog.look.dto.LookResponse;
import com.glowmodest.catalog.look.service.LookService;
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
@RequestMapping("/api/v1/looks")
public class LookController {

    private final LookService service;

    public LookController(LookService service) {
        this.service = service;
    }

    @PostMapping
    @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.CREATED)
    public ResponseEntity<LookResponse> create(@Valid @RequestBody LookRequest request) {
        LookResponse response = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    public Page<LookResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String occasion,
            @PageableDefault(size = 20, sort = "title") Pageable pageable) {
        return service.search(q, occasion, pageable);
    }

    @GetMapping("/{id}")
    public LookResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    public LookResponse update(@PathVariable Long id, @Valid @RequestBody LookRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
