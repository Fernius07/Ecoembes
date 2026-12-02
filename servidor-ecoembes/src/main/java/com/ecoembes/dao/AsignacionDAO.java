package com.ecoembes.dao;

import com.ecoembes.dominio.Asignacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;

public interface AsignacionDAO extends JpaRepository<Asignacion, Long> {

    @Query("SELECT COUNT(a) > 0 FROM Asignacion a JOIN a.contenedores c "
            + "WHERE UPPER(c.id) = UPPER(:idContenedor) AND a.fecha = :fecha")
    boolean estaContenedorAsignadoEnFecha(@Param("idContenedor") String idContenedor,
                                          @Param("fecha") LocalDate fecha);
}
