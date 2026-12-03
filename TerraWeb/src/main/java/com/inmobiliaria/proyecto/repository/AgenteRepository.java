package com.inmobiliaria.proyecto.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.inmobiliaria.proyecto.models.Agente;
import java.util.List;

public interface AgenteRepository extends JpaRepository<Agente, Long> {

    long countByActivoTrue();

    boolean existsByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCaseAndIdNot(String correo, Long id);

    /**
     * Checks whether a DNI is already assigned to an agent.
     *
     * @param dni the DNI to check
     * @return {@code true} when an agent already uses the DNI
     */
    boolean existsByDni(String dni);

    /**
     * Checks whether another agent uses a DNI.
     *
     * @param dni the DNI to check
     * @param id the agent identifier to exclude
     * @return {@code true} when another agent already uses the DNI
     */
    boolean existsByDniAndIdNot(String dni, Long id);

    List<Agente> findByActivoTrueOrderByNombreAsc();
}
