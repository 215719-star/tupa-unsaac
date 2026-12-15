package pe.edu.unsaac.tupa.servicios;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.edu.unsaac.tupa.dto.CambioClaveRequest;
import pe.edu.unsaac.tupa.dto.LoginRequest;
import pe.edu.unsaac.tupa.dto.LoginRespuesta;
import pe.edu.unsaac.tupa.dto.RegistroRequest;
import pe.edu.unsaac.tupa.dto.UsuarioDTO;
import pe.edu.unsaac.tupa.entidades.Carrera;
import pe.edu.unsaac.tupa.entidades.Facultad;
import pe.edu.unsaac.tupa.entidades.Usuario;
import pe.edu.unsaac.tupa.excepciones.ConflictoException;
import pe.edu.unsaac.tupa.excepciones.CredencialesException;
import pe.edu.unsaac.tupa.excepciones.ValidacionException;
import pe.edu.unsaac.tupa.repositorios.CarreraRepositorio;
import pe.edu.unsaac.tupa.repositorios.FacultadRepositorio;
import pe.edu.unsaac.tupa.repositorios.UsuarioRepositorio;

/** Inicio de sesión y registro de cuentas de solicitantes. */
@Service
public class AutenticacionServicio {

    static final Pattern CODIGO = Pattern.compile("^[0-9]{6,11}$");
    static final Pattern TELEFONO = Pattern.compile("^[0-9]{9}$");
    static final Pattern CORREO = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    // Máximos según las columnas de la base; BCrypt no admite contraseñas de más de 72 bytes
    static final int MAX_NOMBRES = 150;
    static final int MAX_CORREO = 120;
    static final int MAX_BYTES_CLAVE = 72;
    static final List<String> TIPOS_DOCUMENTO = List.of("DNI", "RUC", "CODIGO", "EXTRANJERO");

    private final UsuarioRepositorio usuarios;
    private final FacultadRepositorio facultades;
    private final CarreraRepositorio carreras;
    private final PasswordEncoder encoder;
    private final JwtServicio jwt;

    public AutenticacionServicio(UsuarioRepositorio usuarios, FacultadRepositorio facultades,
                                 CarreraRepositorio carreras, PasswordEncoder encoder, JwtServicio jwt) {
        this.usuarios = usuarios;
        this.facultades = facultades;
        this.carreras = carreras;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    @Transactional(readOnly = true)
    public LoginRespuesta login(LoginRequest r) {
        List<String> errores = new ArrayList<>();
        if (r == null || r.codigo() == null || r.codigo().isBlank()) errores.add("El código, DNI o RUC es obligatorio");
        if (r == null || r.clave() == null || r.clave().isBlank()) errores.add("La contraseña es obligatoria");
        if (!errores.isEmpty()) throw new ValidacionException(errores);

        // Mismo mensaje si falla el código o la clave: no se revela cuál de los dos es
        Usuario u = usuarios.findByCodigo(r.codigo().trim()).orElseThrow(CredencialesException::new);
        if (!u.isActivo() || !encoder.matches(r.clave(), u.getClaveHash())) throw new CredencialesException();
        return new LoginRespuesta(jwt.generar(u), jwt.segundosDeVida(), Mapeo.usuario(u));
    }

    @Transactional
    public void cambiarClave(String codigo, CambioClaveRequest r) {
        String actual = r == null || r.actual() == null ? "" : r.actual();
        String nueva = r == null || r.nueva() == null ? "" : r.nueva();
        Usuario u = usuarios.findByCodigo(codigo).orElseThrow(CredencialesException::new);
        // Se usa 400 y no 401 para que un error al escribir no cierre la sesión
        if (!encoder.matches(actual, u.getClaveHash())) throw new ValidacionException("La contraseña actual no es correcta");
        if (nueva.length() < 8) throw new ValidacionException("La contraseña nueva debe tener al menos 8 caracteres");
        if (nueva.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > MAX_BYTES_CLAVE) throw new ValidacionException("La contraseña nueva es demasiado larga");
        if (nueva.equals(actual)) throw new ValidacionException("La contraseña nueva debe ser distinta de la actual");
        u.setClaveHash(encoder.encode(nueva));
        usuarios.save(u);
    }

    @Transactional
    public LoginRespuesta registro(RegistroRequest r) {
        List<String> errores = new ArrayList<>();
        if (r == null) throw new ValidacionException("Faltan los datos del registro");
        String codigo = r.codigo() == null ? "" : r.codigo().trim();
        String nombres = r.nombres() == null ? "" : r.nombres().trim();
        String correo = r.correo() == null ? "" : r.correo().trim();
        String tipo = r.tipoDocumento() == null || r.tipoDocumento().isBlank() ? "DNI" : r.tipoDocumento().trim();

        if (!CODIGO.matcher(codigo).matches()) errores.add("El código, DNI o RUC debe tener de 6 a 11 dígitos");
        if (!TIPOS_DOCUMENTO.contains(tipo)) errores.add("Tipo de documento no válido");
        if (nombres.length() < 5) errores.add("Escribe tus nombres y apellidos completos");
        if (nombres.length() > MAX_NOMBRES) errores.add("Los nombres no pueden pasar de 150 caracteres");
        if (!CORREO.matcher(correo).matches()) errores.add("Escribe un correo electrónico válido");
        if (correo.length() > MAX_CORREO) errores.add("El correo no puede pasar de 120 caracteres");
        if (r.telefono() != null && !r.telefono().isBlank() && !TELEFONO.matcher(r.telefono().trim()).matches())
            errores.add("El teléfono móvil debe tener 9 dígitos");
        if (r.clave() == null || r.clave().length() < 8) errores.add("La contraseña debe tener al menos 8 caracteres");
        else if (r.clave().getBytes(StandardCharsets.UTF_8).length > MAX_BYTES_CLAVE) errores.add("La contraseña es demasiado larga (máximo 72)");

        Facultad facultad = null;
        Carrera carrera = null;
        if (r.facultadId() != null) {
            facultad = facultades.findById(r.facultadId()).orElse(null);
            if (facultad == null) errores.add("La facultad elegida no existe");
        }
        if (r.carreraId() != null) {
            carrera = carreras.findById(r.carreraId()).orElse(null);
            if (carrera == null || (facultad != null && !carrera.getFacultad().getId().equals(facultad.getId())))
                errores.add("La carrera no pertenece a la facultad elegida");
        }
        if (!errores.isEmpty()) throw new ValidacionException(errores);

        if (usuarios.existsByCodigo(codigo)) throw new ConflictoException("Ya existe una cuenta con ese código, DNI o RUC");
        if (usuarios.existsByCorreoIgnoreCase(correo)) throw new ConflictoException("Ya existe una cuenta con ese correo");

        Usuario u = new Usuario();
        u.setCodigo(codigo);
        u.setTipoDocumento(tipo);
        u.setNombres(nombres);
        u.setCorreo(correo);
        u.setTelefono(r.telefono() == null || r.telefono().isBlank() ? null : r.telefono().trim());
        u.setFacultad(facultad);
        u.setCarrera(carrera);
        u.setRol("USUARIO");
        u.setClaveHash(encoder.encode(r.clave()));
        u = usuarios.save(u);
        return new LoginRespuesta(jwt.generar(u), jwt.segundosDeVida(), Mapeo.usuario(u));
    }

    @Transactional(readOnly = true)
    public UsuarioDTO perfil(String codigo) {
        return Mapeo.usuario(usuarios.findByCodigo(codigo).orElseThrow(CredencialesException::new));
    }
}
