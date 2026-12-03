package com.example.autoservice.repository;

import com.example.autoservice.entity.SparePart;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SparePartRepository extends JpaRepository<SparePart, Long> {

    Optional<SparePart> findBySku(String sku);
}
