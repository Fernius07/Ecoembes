package com.ecoembes.dao;

import com.ecoembes.dominio.PlantaReciclaje;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PlantaDAO extends JpaRepository<PlantaReciclaje, String> {

    Optional<PlantaReciclaje> findByIdIgnoreCase(String id);
}
