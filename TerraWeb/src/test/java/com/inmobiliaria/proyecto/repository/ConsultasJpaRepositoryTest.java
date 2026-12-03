package com.inmobiliaria.proyecto.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import java.util.Map;
import java.util.stream.Collectors;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import com.inmobiliaria.proyecto.models.Agente;
import com.inmobiliaria.proyecto.models.Propiedad;
import com.inmobiliaria.proyecto.models.SolicitudVisita;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:terraweb-jpa-tests;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class ConsultasJpaRepositoryTest {

    @Autowired
    private PropiedadRepository propiedadRepository;

    @Autowired
    private AgenteRepository agenteRepository;

    @Autowired
    private SolicitudVisitaRepository solicitudVisitaRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void catalogoJpqlFiltraPorModalidadDistritoTipoHabitacionesEstadoYAgente() {
        Agente agente = agenteRepository.saveAndFlush(agente("Ana"));
        Agente otroAgente = agenteRepository.saveAndFlush(agente("Luis"));
        propiedadRepository.saveAndFlush(propiedad(
                "Casa pública", "Venta", "Piura", "Casa", 3, true, "DISPONIBLE", agente));
        propiedadRepository.saveAndFlush(propiedad(
                "Casa con menos habitaciones", "Venta", "Piura", "Casa", 2, true, "DISPONIBLE", agente));
        propiedadRepository.saveAndFlush(propiedad(
                "Casa retirada", "Venta", "Piura", "Casa", 4, true, "VENDIDA", agente));
        propiedadRepository.saveAndFlush(propiedad(
                "Casa no publicada", "Venta", "Piura", "Casa", 4, false, "DISPONIBLE", agente));
        propiedadRepository.saveAndFlush(propiedad(
                "Casa de otro agente", "Venta", "Piura", "Casa", 4, true, "RESERVADA", otroAgente));

        var resultados = propiedadRepository.buscarCatalogoPublico(
                " venta ", "PIURA", "CASA", 3, agente.getId());

        assertEquals(1, resultados.size());
        assertEquals("Casa pública", resultados.get(0).getTitulo());
        assertEquals(agente.getId(), resultados.get(0).getAgente().getId());
    }

    @Test
    void solicitudesJpqlFiltraYAgrupaPorEstadoYPermiteDesvincularAgente() {
        Agente agente = agenteRepository.saveAndFlush(agente("María"));
        SolicitudVisita nueva = solicitud("NUEVA", false, "Casa del centro", "ana@example.com", agente);
        SolicitudVisita nuevaDos = solicitud("NUEVA", false, "Departamento", "luz@example.com", null);
        SolicitudVisita cerrada = solicitud("CERRADA", true, "Casa del norte", "sol@example.com", agente);
        solicitudVisitaRepository.saveAndFlush(nueva);
        solicitudVisitaRepository.saveAndFlush(nuevaDos);
        solicitudVisitaRepository.saveAndFlush(cerrada);

        var resultados = solicitudVisitaRepository.buscarConFiltros("nueva", false, "CASA");
        Map<String, Long> conteos = solicitudVisitaRepository.contarAgrupadasPorEstado().stream()
                .collect(Collectors.toMap(conteo -> conteo.estado(), conteo -> conteo.cantidad()));

        assertEquals(1, resultados.size());
        assertEquals("ana@example.com", resultados.get(0).getCorreo());
        assertEquals(Map.of("NUEVA", 2L, "CERRADA", 1L), conteos);

        solicitudVisitaRepository.desvincularAgente(agente.getId());
        entityManager.clear();

        assertNull(solicitudVisitaRepository.findById(nueva.getId()).orElseThrow().getAgente());
        assertNull(solicitudVisitaRepository.findById(cerrada.getId()).orElseThrow().getAgente());
        assertNull(solicitudVisitaRepository.findById(nuevaDos.getId()).orElseThrow().getAgente());
    }

    private Agente agente(String nombre) {
        Agente agente = new Agente();
        agente.setNombre(nombre);
        agente.setCorreo(nombre.toLowerCase() + "@terraweb.test");
        return agente;
    }

    private Propiedad propiedad(
            String titulo,
            String modalidad,
            String distrito,
            String tipo,
            int habitaciones,
            boolean publicada,
            String estado,
            Agente agente) {
        Propiedad propiedad = new Propiedad();
        propiedad.setTitulo(titulo);
        propiedad.setPrecio(new BigDecimal("100000"));
        propiedad.setModalidad(modalidad);
        propiedad.setDistrito(distrito);
        propiedad.setTipo(tipo);
        propiedad.setHabitaciones(habitaciones);
        propiedad.setPublicada(publicada);
        propiedad.setEstado(estado);
        propiedad.setAgente(agente);
        return propiedad;
    }

    private SolicitudVisita solicitud(
            String estado,
            boolean archivada,
            String tituloPropiedad,
            String correo,
            Agente agente) {
        SolicitudVisita solicitud = new SolicitudVisita();
        solicitud.setNombre("Cliente de prueba");
        solicitud.setCorreo(correo);
        solicitud.setEstado(estado);
        solicitud.setArchivada(archivada);
        solicitud.setTituloPropiedad(tituloPropiedad);
        solicitud.setAgente(agente);
        return solicitud;
    }
}