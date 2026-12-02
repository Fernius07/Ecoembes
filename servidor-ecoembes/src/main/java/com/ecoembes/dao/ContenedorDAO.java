package com.ecoembes.dao;

import com.ecoembes.dominio.Contenedor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ContenedorDAO extends JpaRepository<Contenedor, String> {

    Optional<Contenedor> findByIdIgnoreCase(String id);

    boolean existsByIdIgnoreCase(String id);

    List<Contenedor> findByCodigoPostalIgnoreCase(String codigoPostal);
}
