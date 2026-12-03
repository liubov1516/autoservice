package com.example.autoservice.service;

import com.example.autoservice.dto.MechanicDto;
import com.example.autoservice.entity.Mechanic;
import com.example.autoservice.repository.MechanicRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class MechanicService {

    private final MechanicRepository repository;

    public MechanicService(MechanicRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<MechanicDto> findAll() {
        return repository.findAll().stream().map(MechanicService::toDto).toList();
    }

    @Transactional
    public MechanicDto create(MechanicDto dto) {
        Mechanic mechanic = new Mechanic(dto.fullName(), dto.specialization(), dto.active());
        return toDto(repository.saveAndFlush(mechanic));
    }

    @Transactional
    public MechanicDto update(Long id, MechanicDto dto) {
        Mechanic mechanic = repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Механіка #" + id + " не знайдено"));
        mechanic.setFullName(dto.fullName());
        mechanic.setSpecialization(dto.specialization());
        mechanic.setActive(dto.active());
        return toDto(repository.saveAndFlush(mechanic));
    }

    private static MechanicDto toDto(Mechanic m) {
        return new MechanicDto(m.getId(), m.getFullName(), m.getSpecialization(), m.isActive(),
                m.getCreatedAt(), m.getCreatedBy(), m.getUpdatedAt(), m.getUpdatedBy());
    }
}
