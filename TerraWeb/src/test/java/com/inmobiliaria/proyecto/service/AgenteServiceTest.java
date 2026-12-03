package com.inmobiliaria.proyecto.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import jakarta.validation.Validation;

import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import com.inmobiliaria.proyecto.dto.admin.AgenteAdminFormDto;
import com.inmobiliaria.proyecto.exception.DniEnUsoException;
import com.inmobiliaria.proyecto.mapper.PropiedadMapper;
import com.inmobiliaria.proyecto.models.Agente;
import com.inmobiliaria.proyecto.models.Propiedad;
import com.inmobiliaria.proyecto.repository.AgenteRepository;
import com.inmobiliaria.proyecto.repository.PropiedadRepository;
import com.inmobiliaria.proyecto.repository.SolicitudVisitaRepository;

class AgenteServiceTest {

    @Test
    void guardarRechazaDniDuplicado() {
        AgenteRepository agenteRepository = mock(AgenteRepository.class);
        when(agenteRepository.existsByCorreoIgnoreCase("ana@example.com")).thenReturn(false);
        when(agenteRepository.existsByDni("12345678")).thenReturn(true);
        AgenteService service = crearServicio(agenteRepository);

        assertThrows(DniEnUsoException.class, () -> service.guardar(null, datosAgente("12345678")));

        verify(agenteRepository, never()).save(any(Agente.class));
    }

    @Test
    void guardarEdicionPermiteConservarElDniDelMismoAgente() {
        AgenteRepository agenteRepository = mock(AgenteRepository.class);
        Agente agente = new Agente();
        agente.setId(8L);
        when(agenteRepository.existsByCorreoIgnoreCaseAndIdNot("ana@example.com", 8L)).thenReturn(false);
        when(agenteRepository.existsByDniAndIdNot("12345678", 8L)).thenReturn(false);
        when(agenteRepository.findById(8L)).thenReturn(Optional.of(agente));
        when(agenteRepository.save(any(Agente.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        AgenteService service = crearServicio(agenteRepository);

        Agente guardado = service.guardar(8L, datosAgente("12345678"));

        assertEquals("12345678", guardado.getDni());
        verify(agenteRepository).existsByDniAndIdNot("12345678", 8L);
    }

    @Test
    void dniDebeContenerOchoDigitos() {
        var validatorFactory = Validation.buildDefaultValidatorFactory();
        try {
            var validator = validatorFactory.getValidator();
            AgenteAdminFormDto datos = datosAgente("1234ABCD");

            assertTrue(validator.validate(datos).stream()
                    .anyMatch(error -> "dni".equals(error.getPropertyPath().toString())));
            datos.setDni("12345678");
            assertTrue(validator.validate(datos).stream()
                    .noneMatch(error -> "dni".equals(error.getPropertyPath().toString())));
        } finally {
            validatorFactory.close();
        }
    }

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

    private AgenteService crearServicio(AgenteRepository agenteRepository) {
        return new AgenteService(
                agenteRepository,
                new PropiedadMapper(),
                mock(PropiedadRepository.class),
                mock(SolicitudVisitaRepository.class));
    }

    private AgenteAdminFormDto datosAgente(String dni) {
        AgenteAdminFormDto datos = new AgenteAdminFormDto();
        datos.setNombre("Ana Pérez");
        datos.setDni(dni);
        datos.setCorreo("ana@example.com");
        datos.setCargo("Asesora");
        datos.setEspecialidad("Casas");
        datos.setTelefono("987654321");
        return datos;
    }
}