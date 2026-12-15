package pe.edu.unsaac.tupa.controladores;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import pe.edu.unsaac.tupa.dto.LoginRequest;
import pe.edu.unsaac.tupa.dto.LoginRespuesta;
import pe.edu.unsaac.tupa.dto.UsuarioDTO;
import pe.edu.unsaac.tupa.excepciones.ConflictoException;
import pe.edu.unsaac.tupa.excepciones.CredencialesException;
import pe.edu.unsaac.tupa.excepciones.ManejadorErrores;
import pe.edu.unsaac.tupa.servicios.AutenticacionServicio;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock AutenticacionServicio servicio;
    @InjectMocks AuthController controlador;
    MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.standaloneSetup(controlador).setControllerAdvice(new ManejadorErrores()).build();
    }

    @Test
    @DisplayName("POST /api/auth/login con credenciales correctas responde 200 con token y rol")
    void loginCorrecto() throws Exception {
        UsuarioDTO u = new UsuarioDTO(1, "215719", "CODIGO", "Brayan Isau Choque Mamani", "215719@unsaac.edu.pe", null, null,
                null, null, null, null, "USUARIO", null, null, true);
        when(servicio.login(new LoginRequest("215719", "Tupa2026!"))).thenReturn(new LoginRespuesta("abc.def.ghi", 28800, u));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"215719\",\"clave\":\"Tupa2026!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("abc.def.ghi"))
                .andExpect(jsonPath("$.usuario.rol").value("USUARIO"));
    }

    @Test
    @DisplayName("POST /api/auth/login con contraseña incorrecta responde 401")
    void loginIncorrecto() throws Exception {
        when(servicio.login(new LoginRequest("215719", "mala"))).thenThrow(new CredencialesException());

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"215719\",\"clave\":\"mala\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Código o contraseña incorrectos"));
    }

    @Test
    @DisplayName("POST /api/auth/registro con un código ya usado responde 409")
    void registroRepetido() throws Exception {
        when(servicio.registro(org.mockito.ArgumentMatchers.any())).thenThrow(new ConflictoException("Ya existe una cuenta con ese código, DNI o RUC"));

        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"215719\",\"nombres\":\"Brayan Choque\",\"correo\":\"a@b.com\",\"clave\":\"Clave2026\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Ya existe una cuenta con ese código, DNI o RUC"));
    }

    @Test
    @DisplayName("GET /api/salud responde ok")
    void salud() throws Exception {
        mvc.perform(get("/api/salud")).andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("ok"));
    }
}
