package pe.edu.unsaac.tupa.servicios;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import pe.edu.unsaac.tupa.entidades.Usuario;

/** Crea el token JWT (HS256) que recibe el cliente al iniciar sesión. Lleva el código y el rol del usuario. */
@Service
public class JwtServicio {

    private final JwtEncoder encoder;
    private final long horas;

    public JwtServicio(JwtEncoder encoder, @Value("${jwt.horas:8}") long horas) {
        this.encoder = encoder;
        this.horas = horas;
    }

    public long segundosDeVida() {
        return horas * 3600;
    }

    public String generar(Usuario u) {
        Instant ahora = Instant.now();
        JwtClaimsSet datos = JwtClaimsSet.builder()
                .issuer("tupa-unsaac")
                .issuedAt(ahora)
                .expiresAt(ahora.plus(horas, ChronoUnit.HOURS))
                .subject(u.getCodigo())
                .claim("nombre", u.getNombres())
                .claim("rol", u.getRol())
                .build();
        JwsHeader cabecera = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(cabecera, datos)).getTokenValue();
    }
}
