package com.inmobiliaria.proyecto.service;

import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import com.inmobiliaria.proyecto.mapper.PropiedadMapper;
import com.inmobiliaria.proyecto.models.Agente;
import com.inmobiliaria.proyecto.models.Propiedad;
import com.inmobiliaria.proyecto.repository.AgenteRepository;
import com.inmobiliaria.proyecto.repository.PropiedadRepository;
import com.inmobiliaria.proyecto.repository.SolicitudVisitaRepository;

class AgenteServiceTest {

    @Test
    void eliminarDesvinculaPropiedadesYSolicitudesAntesDeBorrarAgente() {
        AgenteRepository agenteRepository = mock(AgenteRepository.class);
        PropiedadRepository propiedadRepository = mock(PropiedadRepository.class);
        SolicitudVisitaRepository solicitudVisitaRepository = mock(SolicitudVisitaRepository.class);
        Agente agente = new Agente();
        agente.setId(8L);
        Propiedad propiedad = new Propiedad();
        propiedad.setAgente(agente);
        when(agenteRepository.findById(8L)).thenReturn(Optional.of(agente));
        when(propiedadRepository.findByAgente_Id(8L)).thenReturn(List.of(propiedad));

        AgenteService service = new AgenteService(
                agenteRepository,
                new PropiedadMapper(),
                propiedadRepository,
                solicitudVisitaRepository);

        service.eliminar(8L);

        InOrder orden = inOrder(propiedadRepository, solicitudVisitaRepository, agenteRepository);
        orden.verify(propiedadRepository).saveAll(List.of(propiedad));
        orden.verify(solicitudVisitaRepository).desvincularAgente(8L);
        orden.verify(agenteRepository).delete(agente);
    }
}