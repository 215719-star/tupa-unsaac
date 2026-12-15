package pe.edu.unsaac.tupa.config;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import pe.edu.unsaac.tupa.entidades.Usuario;
import pe.edu.unsaac.tupa.repositorios.UsuarioRepositorio;

/** Rechaza (401) el token de una cuenta desactivada o eliminada, aunque el token no haya vencido. */
public class ValidadorCuentaActiva implements OAuth2TokenValidator<Jwt> {

    private final UsuarioRepositorio usuarios;

    public ValidadorCuentaActiva(UsuarioRepositorio usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        if (usuarios.findByCodigo(token.getSubject()).map(Usuario::isActivo).orElse(false))
            return OAuth2TokenValidatorResult.success();
        return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "La cuenta no está activa", null));
    }
}
