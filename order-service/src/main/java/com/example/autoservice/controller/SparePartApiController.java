package com.example.autoservice.controller;

import com.example.autoservice.dto.SparePartDto;
import com.example.autoservice.service.SparePartService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Запчастини: створюються CSV-імпортом (див. /api/admin/imports/parts), тут - перегляд і ручна правка.
@RestController
@RequestMapping("/api/parts")
public class SparePartApiController {

    private final SparePartService service;

    public SparePartApiController(SparePartService service) {
        this.service = service;
    }

    @GetMapping
    public List<SparePartDto> getAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public SparePartDto getOne(@PathVariable("id") Long id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    public SparePartDto update(@PathVariable("id") Long id, @Valid @RequestBody SparePartDto dto) {
        return service.update(id, dto);
    }
}
