package com.plassb.dao;

import com.plassb.dominio.NotificacionAsignacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificacionAsignacionDAO extends JpaRepository<NotificacionAsignacion, Long> {

    List<NotificacionAsignacion> findAllByOrderByIdAsc();
}
