package com.plassb.dao;

import com.plassb.dominio.CapacidadDiaria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface CapacidadDiariaDAO extends JpaRepository<CapacidadDiaria, LocalDate> {

    List<CapacidadDiaria> findAllByOrderByFechaAsc();
}
