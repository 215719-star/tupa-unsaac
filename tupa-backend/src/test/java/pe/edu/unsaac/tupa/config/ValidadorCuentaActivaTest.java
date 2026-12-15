package pe.edu.unsaac.tupa.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import pe.edu.unsaac.tupa.entidades.Usuario;
import pe.edu.unsaac.tupa.repositorios.UsuarioRepositorio;

class ValidadorCuentaActivaTest {

    UsuarioRepositorio usuarios = mock(UsuarioRepositorio.class);
    Jwt token = Jwt.withTokenValue("t").header("alg", "HS256").subject("20000001").build();

    private boolean rechaza(boolean activo) {
        Usuario u = new Usuario();
        u.setActivo(activo);
        when(usuarios.findByCodigo("20000001")).thenReturn(Optional.of(u));
        return new ValidadorCuentaActiva(usuarios).validate(token).hasErrors();
    }

    @Test
    @DisplayName("acepta el token de una cuenta activa")
    void cuentaActiva() {
        assertThat(rechaza(true)).isFalse();
    }

    @Test
    @DisplayName("rechaza el token de una cuenta desactivada")
    void cuentaDesactivada() {
        assertThat(rechaza(false)).isTrue();
    }
}
