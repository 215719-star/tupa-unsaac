package pe.edu.unsaac.tupa.controladores;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import pe.edu.unsaac.tupa.dto.NuevoTramite;
import pe.edu.unsaac.tupa.dto.TramiteDTO;
import pe.edu.unsaac.tupa.excepciones.ConflictoException;
import pe.edu.unsaac.tupa.excepciones.ManejadorErrores;
import pe.edu.unsaac.tupa.excepciones.NoEncontradoException;
import pe.edu.unsaac.tupa.excepciones.ValidacionException;
import pe.edu.unsaac.tupa.servicios.TramiteServicio;

// Capa web con MockMvc: el servicio es un mock y el usuario autenticado se simula con .principal(...)
@ExtendWith(MockitoExtension.class)
class TramiteControllerTest {

    @Mock TramiteServicio servicio;
    @InjectMocks TramiteController controlador;
    MockMvc mvc;

    UsernamePasswordAuthenticationToken alumno = new UsernamePasswordAuthenticationToken("215719", null, List.of());

    TramiteDTO dto(String estado) {
        return new TramiteDTO(1, "EXP-2026-0001", 1, "Constancia de estudios", "Dirección de Escuela", new BigDecimal("10.00"),
                "Brayan Isau Choque Mamani", "215719", "", "215719@unsaac.edu.pe", "987654321", "Solicitud", null,
                "Constancia de estudios", "Para prácticas", "49625", estado, "14/12/2026 10:00", List.of(), List.of());
    }

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.standaloneSetup(controlador).setControllerAdvice(new ManejadorErrores()).build();
    }

    @Test
    @DisplayName("GET /api/tramites/mis responde 200 con la lista del usuario")
    void misTramites() throws Exception {
        when(servicio.mis("215719")).thenReturn(List.of(dto("Registrado")));

        mvc.perform(get("/api/tramites/mis").principal(alumno))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("EXP-2026-0001"))
                .andExpect(jsonPath("$[0].estado").value("Registrado"));
    }

    @Test
    @DisplayName("GET seguimiento de un expediente inexistente responde 404 con el mensaje de error")
    void seguimientoInexistente() throws Exception {
        when(servicio.seguimiento("EXP-2026-0099", "215719")).thenThrow(new NoEncontradoException("No se encontró el expediente EXP-2026-0099"));

        mvc.perform(get("/api/tramites/seguimiento/EXP-2026-0099").principal(alumno))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("No se encontró el expediente EXP-2026-0099"));
    }

    @Test
    @DisplayName("POST /api/tramites (multipart) responde 200 con el código del expediente")
    void registrarTramite() throws Exception {
        when(servicio.registrar(eq("215719"), any(NuevoTramite.class))).thenReturn(dto("Registrado"));

        mvc.perform(multipart("/api/tramites")
                        .file(new MockMultipartFile("archivos", "a.pdf", "application/pdf", "x".getBytes()))
                        .param("procedimientoId", "1")
                        .param("requisitoIds", "1")
                        .param("aclaracion", "Para postular a prácticas")
                        .principal(alumno))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("EXP-2026-0001"));
    }

    @Test
    @DisplayName("POST /api/tramites con datos inválidos responde 400 con la lista de errores")
    void registrarInvalido() throws Exception {
        when(servicio.registrar(eq("215719"), any(NuevoTramite.class)))
                .thenThrow(new ValidacionException(List.of("Falta adjuntar: Copia de DNI", "Ingresa la clave de pago")));

        mvc.perform(multipart("/api/tramites").param("procedimientoId", "1").principal(alumno))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0]").value("Falta adjuntar: Copia de DNI"))
                .andExpect(jsonPath("$.errores.length()").value(2));
    }

    @Test
    @DisplayName("PUT /api/tramites/{id}/estado responde 200 al aprobar")
    void aprobar() throws Exception {
        when(servicio.cambiarEstado(1, "Aprobado", "215719")).thenReturn(dto("Aprobado"));

        mvc.perform(put("/api/tramites/1/estado").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"Aprobado\"}").principal(alumno))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Aprobado"));
    }

    @Test
    @DisplayName("PUT /api/tramites/{id}/estado responde 409 si faltan documentos por validar")
    void aprobarConflicto() throws Exception {
        when(servicio.cambiarEstado(1, "Aprobado", "215719"))
                .thenThrow(new ConflictoException("Todos los documentos deben estar validados para aprobar"));

        mvc.perform(put("/api/tramites/1/estado").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"Aprobado\"}").principal(alumno))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Todos los documentos deben estar validados para aprobar"));
    }

    @Test
    @DisplayName("PUT /api/documentos/{id}/observar responde 400 si el motivo es muy corto")
    void observarMotivoCorto() throws Exception {
        when(servicio.observarDocumento(2, "no", "215719")).thenThrow(new ValidacionException("Escribe el motivo de la observación (mínimo 5 caracteres)"));

        mvc.perform(put("/api/documentos/2/observar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"no\"}").principal(alumno))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Escribe el motivo de la observación (mínimo 5 caracteres)"));
    }
}
