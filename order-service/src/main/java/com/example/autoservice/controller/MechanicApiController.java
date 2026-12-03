package com.example.autoservice.controller;

import com.example.autoservice.dto.MechanicDto;
import com.example.autoservice.service.MechanicService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/mechanics")
public class MechanicApiController {

    private final MechanicService service;

    public MechanicApiController(MechanicService service) {
        this.service = service;
    }

    @GetMapping
    public List<MechanicDto> getAll() {
        return service.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MechanicDto create(@Valid @RequestBody MechanicDto dto) {
        return service.create(dto);
    }

    @PutMapping("/{id}")
    public MechanicDto update(@PathVariable("id") Long id, @Valid @RequestBody MechanicDto dto) {
        return service.update(id, dto);
    }
}
