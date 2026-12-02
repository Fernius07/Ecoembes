package com.ecoembes.dao;

import com.ecoembes.dominio.PersonalEcoembes;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PersonalDAO extends JpaRepository<PersonalEcoembes, String> {

    Optional<PersonalEcoembes> findByEmailIgnoreCase(String email);
}
