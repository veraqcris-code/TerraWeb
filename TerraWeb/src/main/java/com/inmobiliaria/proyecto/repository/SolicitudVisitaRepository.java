package com.inmobiliaria.proyecto.repository;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import com.inmobiliaria.proyecto.dto.admin.SolicitudVisitaEstadoConteoDto;
import com.inmobiliaria.proyecto.models.SolicitudVisita;

public interface SolicitudVisitaRepository extends JpaRepository<SolicitudVisita, Long> {

    @EntityGraph(attributePaths = {"propiedad", "propiedad.agente", "agente"})
    List<SolicitudVisita> findByArchivadaOrderByFechaSolicitudDesc(boolean archivada, Pageable pageable);

    @EntityGraph(attributePaths = {"propiedad", "propiedad.agente", "agente"})
    List<SolicitudVisita> findAllByOrderByFechaSolicitudDesc();

    @Query("""
            SELECT DISTINCT s
            FROM SolicitudVisita s
            LEFT JOIN FETCH s.propiedad propiedad
            LEFT JOIN FETCH propiedad.agente
            LEFT JOIN FETCH s.agente
            WHERE (:estado IS NULL OR :estado = ''
                   OR LOWER(COALESCE(s.estado, 'NUEVA')) = LOWER(:estado))
              AND (:archivada IS NULL OR s.archivada = :archivada)
              AND (:filtro IS NULL OR :filtro = ''
                   OR LOWER(COALESCE(s.nombre, '')) LIKE CONCAT('%', LOWER(:filtro), '%')
                   OR LOWER(COALESCE(s.correo, '')) LIKE CONCAT('%', LOWER(:filtro), '%')
                   OR LOWER(COALESCE(propiedad.titulo, s.tituloPropiedad, ''))
                      LIKE CONCAT('%', LOWER(:filtro), '%'))
            ORDER BY s.fechaSolicitud DESC, s.id DESC
            """)
    List<SolicitudVisita> buscarConFiltros(
            @Param("estado") String estado,
            @Param("archivada") Boolean archivada,
            @Param("filtro") String filtro);

    @Query("""
            SELECT new com.inmobiliaria.proyecto.dto.admin.SolicitudVisitaEstadoConteoDto(
                COALESCE(s.estado, 'NUEVA'), COUNT(s))
            FROM SolicitudVisita s
            GROUP BY COALESCE(s.estado, 'NUEVA')
            ORDER BY COALESCE(s.estado, 'NUEVA')
            """)
    List<SolicitudVisitaEstadoConteoDto> contarAgrupadasPorEstado();

    long countByArchivadaFalse();

    @Transactional
    @Modifying
    @Query("update SolicitudVisita solicitud set solicitud.propiedad = null where solicitud.propiedad.id = :propiedadId")
    void desvincularPropiedad(@Param("propiedadId") Long propiedadId);

    @Transactional
    @Modifying
    @Query("UPDATE SolicitudVisita s SET s.agente = null WHERE s.agente.id = :agenteId")
    void desvincularAgente(@Param("agenteId") Long agenteId);
}
