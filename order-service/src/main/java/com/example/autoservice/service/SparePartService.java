package com.example.autoservice.service;

import com.example.autoservice.dto.SparePartDto;
import com.example.autoservice.entity.SparePart;
import com.example.autoservice.repository.SparePartRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class SparePartService {

    private final SparePartRepository repository;

    public SparePartService(SparePartRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<SparePartDto> findAll() {
        return repository.findAll().stream().map(SparePartService::toDto).toList();
    }

    @Transactional(readOnly = true)
    public SparePartDto findById(Long id) {
        return toDto(load(id));
    }

    // Ручна правка людиною: в audit createdBy лишається автор (напр. імпорт), а updatedBy стає користувачем
    @Transactional
    public SparePartDto update(Long id, SparePartDto dto) {
        SparePart part = load(id);
        part.setName(dto.name());
        part.setPrice(dto.price());
        part.setQuantity(dto.quantity());
        return toDto(repository.saveAndFlush(part));
    }

    private SparePart load(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Запчастину #" + id + " не знайдено"));
    }

    static SparePartDto toDto(SparePart p) {
        return new SparePartDto(p.getId(), p.getSku(), p.getName(), p.getPrice(), p.getQuantity(),
                p.getCreatedAt(), p.getCreatedBy(), p.getUpdatedAt(), p.getUpdatedBy());
    }
}
