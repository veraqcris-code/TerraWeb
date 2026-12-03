package com.inmobiliaria.proyecto.controller.api;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.inmobiliaria.proyecto.dto.admin.SolicitudVisitaAdminDto;
import com.inmobiliaria.proyecto.service.AgenteService;
import com.inmobiliaria.proyecto.service.AdminDashboardService;
import com.inmobiliaria.proyecto.service.ConfiguracionAdminService;
import com.inmobiliaria.proyecto.service.PropiedadService;
import com.inmobiliaria.proyecto.service.SolicitudVisitaService;
import com.inmobiliaria.proyecto.service.UsuarioService;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests the administrator's Excel report endpoint.
 */
class AdminPanelRestControllerTest {

    private MockMvc mockMvc;
    private SolicitudVisitaService solicitudVisitaService;

    @BeforeEach
    void setUp() {
        solicitudVisitaService = mock(SolicitudVisitaService.class);
        AdminPanelRestController controller = new AdminPanelRestController(
                mock(AdminDashboardService.class),
                solicitudVisitaService,
                mock(PropiedadService.class),
                mock(AgenteService.class),
                mock(ConfiguracionAdminService.class),
                mock(UsuarioService.class),
                mock(SessionRegistry.class));
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void exportsAllVisitRequestsAsStyledXlsx() throws Exception {
        when(solicitudVisitaService.listarTodas()).thenReturn(List.of(new SolicitudVisitaAdminDto(
                42L,
                "Ana Pérez",
                "+51 987 654 321",
                "ana@example.com",
                "Casa en Lima",
                LocalDate.of(2026, 12, 8),
                LocalDateTime.of(2026, 12, 3, 10, 30),
                false,
                "NUEVA",
                9L,
                "Luis Soto")));

        MvcResult result = mockMvc.perform(get("/api/v1/admin/solicitudes/reporte-excel"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andExpect(header().string(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"reporte-solicitudes-pd.xlsx\""))
                .andReturn();

        try (XSSFWorkbook workbook = new XSSFWorkbook(
                new ByteArrayInputStream(result.getResponse().getContentAsByteArray()))) {
            var sheet = workbook.getSheet("Solicitudes");
            assertEquals(
                    "REPORTE DE SOLICITUDES DE VISITA - P&D REAL ESTATE",
                    sheet.getRow(0).getCell(0).getStringCellValue());
            String[] expectedHeaders = {
                    "ID", "Cliente", "Propiedad", "Correo Electrónico", "Teléfono / WhatsApp",
                    "Asesor Asignado", "Fecha de Visita", "Estado"
            };
            for (int column = 0; column < expectedHeaders.length; column++) {
                assertEquals(expectedHeaders[column], sheet.getRow(1).getCell(column).getStringCellValue());
            }

            XSSFCellStyle headerStyle = (XSSFCellStyle) sheet.getRow(1).getCell(0).getCellStyle();
            assertArrayEquals(new byte[] {0x13, 0x14, 0x1C},
                    headerStyle.getFillForegroundXSSFColor().getRGB());
            assertTrue(headerStyle.getFont().getBold());
            assertEquals(IndexedColors.WHITE.getIndex(), headerStyle.getFont().getColor());
            assertEquals(BorderStyle.THIN, headerStyle.getBorderBottom());

            var dataRow = sheet.getRow(2);
            assertEquals(42, dataRow.getCell(0).getNumericCellValue());
            assertEquals("Ana Pérez", dataRow.getCell(1).getStringCellValue());
            assertEquals("Luis Soto", dataRow.getCell(5).getStringCellValue());
            assertEquals("08/12/2026", dataRow.getCell(6).getStringCellValue());
            assertEquals("NUEVA", dataRow.getCell(7).getStringCellValue());
            assertEquals(BorderStyle.THIN, dataRow.getCell(1).getCellStyle().getBorderBottom());
        }

        verify(solicitudVisitaService).listarTodas();
    }
}
