package pe.edu.unsaac.tupa.servicios;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import pe.edu.unsaac.tupa.dto.CambioClaveRequest;
import pe.edu.unsaac.tupa.dto.LoginRequest;
import pe.edu.unsaac.tupa.dto.LoginRespuesta;
import pe.edu.unsaac.tupa.dto.RegistroRequest;
import pe.edu.unsaac.tupa.entidades.Usuario;
import pe.edu.unsaac.tupa.excepciones.ConflictoException;
import pe.edu.unsaac.tupa.excepciones.CredencialesException;
import pe.edu.unsaac.tupa.excepciones.ValidacionException;
import pe.edu.unsaac.tupa.repositorios.CarreraRepositorio;
import pe.edu.unsaac.tupa.repositorios.FacultadRepositorio;
import pe.edu.unsaac.tupa.repositorios.UsuarioRepositorio;

// RF-11: inicio de sesión y registro de cuentas
@ExtendWith(MockitoExtension.class)
class AutenticacionServicioTest {

    @Mock UsuarioRepositorio usuarios;
    @Mock FacultadRepositorio facultades;
    @Mock CarreraRepositorio carreras;
    @Mock PasswordEncoder encoder;
    @Mock JwtServicio jwt;
    @InjectMocks AutenticacionServicio servicio;

    @Test
    @DisplayName("login correcto devuelve el token y el rol del usuario")
    void loginCorrecto() {
        Usuario u = Datos.usuario(1, "215719", "USUARIO", null);
        when(usuarios.findByCodigo("215719")).thenReturn(Optional.of(u));
        when(encoder.matches("Tupa2026!", "hash")).thenReturn(true);
        when(jwt.generar(u)).thenReturn("token-falso");

        LoginRespuesta r = servicio.login(new LoginRequest("215719", "Tupa2026!"));

        assertThat(r.token()).isEqualTo("token-falso");
        assertThat(r.usuario().rol()).isEqualTo("USUARIO");
    }

    @Test
    @DisplayName("login con contraseña incorrecta lanza CredencialesException")
    void loginClaveIncorrecta() {
        when(usuarios.findByCodigo("215719")).thenReturn(Optional.of(Datos.usuario(1, "215719", "USUARIO", null)));
        when(encoder.matches("mala", "hash")).thenReturn(false);

        assertThrows(CredencialesException.class, () -> servicio.login(new LoginRequest("215719", "mala")));
    }

    @Test
    @DisplayName("login de un usuario desactivado lanza CredencialesException sin revisar la contraseña")
    void loginUsuarioInactivo() {
        Usuario u = Datos.usuario(1, "215719", "USUARIO", null);
        u.setActivo(false);
        when(usuarios.findByCodigo("215719")).thenReturn(Optional.of(u));

        assertThrows(CredencialesException.class, () -> servicio.login(new LoginRequest("215719", "Tupa2026!")));
        verify(encoder, never()).matches(any(), any());
    }

    @Test
    @DisplayName("login sin código ni contraseña lanza ValidacionException")
    void loginSinDatos() {
        assertThrows(ValidacionException.class, () -> servicio.login(new LoginRequest(" ", null)));
    }

    @Test
    @DisplayName("registro correcto guarda la contraseña cifrada y el rol USUARIO")
    void registroCorrecto() {
        when(encoder.encode("Clave2026")).thenReturn("hash-bcrypt");
        when(usuarios.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
        when(jwt.generar(any(Usuario.class))).thenReturn("tok");

        servicio.registro(new RegistroRequest("76543210", "DNI", "María Quispe Huamán", "maria@correo.com",
                "912345678", "Clave2026", null, null));

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(captor.capture());
        assertThat(captor.getValue().getClaveHash()).isEqualTo("hash-bcrypt");
        assertThat(captor.getValue().getRol()).isEqualTo("USUARIO");
    }

    @Test
    @DisplayName("registro con código repetido lanza ConflictoException")
    void registroCodigoRepetido() {
        when(usuarios.existsByCodigo("76543210")).thenReturn(true);

        assertThrows(ConflictoException.class, () -> servicio.registro(new RegistroRequest("76543210", "DNI",
                "María Quispe Huamán", "maria@correo.com", null, "Clave2026", null, null)));
        verify(usuarios, never()).save(any());
    }

    @Test
    @DisplayName("registro con datos inválidos informa todos los errores")
    void registroInvalido() {
        ValidacionException e = assertThrows(ValidacionException.class, () -> servicio.registro(
                new RegistroRequest("12", "DNI", "x", "mal", "123", "123", null, null)));

        assertThat(e.getErrores()).hasSizeGreaterThanOrEqualTo(5);
        verify(usuarios, never()).save(any());
    }

    @Test
    @DisplayName("registro con nombres, correo o contraseña demasiado largos informa los errores")
    void registroTextosLargos() {
        RegistroRequest r = new RegistroRequest("215719", "DNI", "x".repeat(151), "x".repeat(120) + "@a.pe",
                null, "x".repeat(73), null, null);

        ValidacionException e = assertThrows(ValidacionException.class, () -> servicio.registro(r));

        assertThat(e.getErrores()).hasSize(3);
        verify(usuarios, never()).save(any());
    }

    @Test
    @DisplayName("cambiar la contraseña exige la actual y guarda la nueva cifrada")
    void cambiarClave() {
        Usuario u = Datos.usuario(1, "215719", "USUARIO", null);
        when(usuarios.findByCodigo("215719")).thenReturn(Optional.of(u));
        when(encoder.matches("Tupa2026!", "hash")).thenReturn(true);
        when(encoder.encode("OtraClave2026")).thenReturn("hash-nuevo");

        servicio.cambiarClave("215719", new CambioClaveRequest("Tupa2026!", "OtraClave2026"));

        assertThat(u.getClaveHash()).isEqualTo("hash-nuevo");
        verify(usuarios).save(u);
    }

    @Test
    @DisplayName("no cambia la contraseña si la actual es incorrecta o la nueva es corta")
    void cambiarClaveInvalida() {
        when(usuarios.findByCodigo("215719")).thenReturn(Optional.of(Datos.usuario(1, "215719", "USUARIO", null)));
        when(encoder.matches("mala", "hash")).thenReturn(false);
        when(encoder.matches("Tupa2026!", "hash")).thenReturn(true);

        assertThrows(ValidacionException.class, () -> servicio.cambiarClave("215719", new CambioClaveRequest("mala", "OtraClave2026")));
        assertThrows(ValidacionException.class, () -> servicio.cambiarClave("215719", new CambioClaveRequest("Tupa2026!", "corta")));
        verify(usuarios, never()).save(any());
    }
}
