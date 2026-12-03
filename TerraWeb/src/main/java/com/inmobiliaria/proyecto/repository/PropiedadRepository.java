package com.inmobiliaria.proyecto.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.inmobiliaria.proyecto.models.Propiedad;

public interface PropiedadRepository extends JpaRepository<Propiedad, Long> {

    List<Propiedad> findByPublicadaTrueOrderByFechaPublicacionDesc(Pageable pageable);

    @Query("""
            SELECT DISTINCT p
            FROM Propiedad p
            LEFT JOIN FETCH p.agente
            LEFT JOIN FETCH p.imagenes
            WHERE p.publicada = true
              AND UPPER(COALESCE(p.estado, '')) IN ('DISPONIBLE', 'RESERVADA')
              AND (:modalidad IS NULL OR :modalidad = ''
                   OR LOWER(TRIM(COALESCE(p.modalidad, ''))) = LOWER(TRIM(:modalidad)))
              AND (:distrito IS NULL OR :distrito = ''
                   OR LOWER(TRIM(COALESCE(p.distrito, ''))) = LOWER(TRIM(:distrito)))
              AND (:tipo IS NULL OR :tipo = ''
                   OR REPLACE(REPLACE(REPLACE(UPPER(COALESCE(p.tipo, '')), ' ', ''), '-', ''), '_', '')
                      = REPLACE(REPLACE(REPLACE(UPPER(:tipo), ' ', ''), '-', ''), '_', ''))
              AND (:habitacionesMinimas IS NULL OR p.habitaciones >= :habitacionesMinimas)
              AND (:agenteId IS NULL OR p.agente.id = :agenteId)
            ORDER BY p.fechaPublicacion DESC, p.id DESC
            """)
    List<Propiedad> buscarCatalogoPublico(
            @Param("modalidad") String modalidad,
            @Param("distrito") String distrito,
            @Param("tipo") String tipo,
            @Param("habitacionesMinimas") Integer habitacionesMinimas,
            @Param("agenteId") Long agenteId);

    Optional<Propiedad> findByIdAndPublicadaTrue(Long id);

    @EntityGraph(attributePaths = {"imagenes", "agente"})
    List<Propiedad> findAllByOrderByFechaPublicacionDescIdDesc();

    @EntityGraph(attributePaths = {"imagenes", "agente"})
    default List<Propiedad> findAllByOrderByFechaPublicacionDesc() {
        return findAllByOrderByFechaPublicacionDescIdDesc();
    }

    @EntityGraph(attributePaths = "imagenes")
    List<Propiedad> findByTituloIn(List<String> titulos);

    List<Propiedad> findByAgente_Id(Long agenteId);

    long countByPublicadaTrue();
}
