package pe.edu.unsaac.tupa.servicios;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.edu.unsaac.tupa.dto.NombreDTO;
import pe.edu.unsaac.tupa.dto.PersonalRequest;
import pe.edu.unsaac.tupa.dto.ProcedimientoDTO;
import pe.edu.unsaac.tupa.dto.ProcedimientoRequest;
import pe.edu.unsaac.tupa.dto.UsuarioDTO;
import pe.edu.unsaac.tupa.entidades.Categoria;
import pe.edu.unsaac.tupa.entidades.Oficina;
import pe.edu.unsaac.tupa.entidades.Procedimiento;
import pe.edu.unsaac.tupa.entidades.Requisito;
import pe.edu.unsaac.tupa.entidades.Usuario;
import pe.edu.unsaac.tupa.excepciones.ConflictoException;
import pe.edu.unsaac.tupa.excepciones.NoEncontradoException;
import pe.edu.unsaac.tupa.excepciones.ValidacionException;
import pe.edu.unsaac.tupa.repositorios.CategoriaRepositorio;
import pe.edu.unsaac.tupa.repositorios.OficinaRepositorio;
import pe.edu.unsaac.tupa.repositorios.ProcedimientoRepositorio;
import pe.edu.unsaac.tupa.repositorios.TramiteRepositorio;
import pe.edu.unsaac.tupa.repositorios.UsuarioRepositorio;

/** Módulos de mantenimiento (solo administrador): categorías, oficinas, procedimientos con requisitos y personal. */
@Service
public class MantenimientoServicio {

    private final CategoriaRepositorio categorias;
    private final OficinaRepositorio oficinas;
    private final ProcedimientoRepositorio procedimientos;
    private final TramiteRepositorio tramites;
    private final UsuarioRepositorio usuarios;
    private final PasswordEncoder encoder;

    public MantenimientoServicio(CategoriaRepositorio categorias, OficinaRepositorio oficinas,
                                 ProcedimientoRepositorio procedimientos, TramiteRepositorio tramites,
                                 UsuarioRepositorio usuarios, PasswordEncoder encoder) {
        this.categorias = categorias;
        this.oficinas = oficinas;
        this.procedimientos = procedimientos;
        this.tramites = tramites;
        this.usuarios = usuarios;
        this.encoder = encoder;
    }

    private static String nombreValido(String nombre, int max) {
        String n = nombre == null ? "" : nombre.trim();
        if (n.length() < 3) throw new ValidacionException("El nombre debe tener al menos 3 caracteres");
        if (n.length() > max) throw new ValidacionException("El nombre no puede pasar de " + max + " caracteres");
        return n;
    }

    // ---------- Categorías ----------

    @Transactional
    public NombreDTO crearCategoria(String nombre) {
        String n = nombreValido(nombre, 100);
        if (categorias.existsByNombreIgnoreCase(n)) throw new ConflictoException("Ya existe una categoría con ese nombre");
        Categoria c = new Categoria();
        c.setNombre(n);
        c = categorias.save(c);
        return new NombreDTO(c.getId(), c.getNombre());
    }

    @Transactional
    public NombreDTO renombrarCategoria(Integer id, String nombre) {
        Categoria c = categorias.findById(id).orElseThrow(() -> new NoEncontradoException("Categoría no encontrada"));
        String n = nombreValido(nombre, 100);
        if (!n.equalsIgnoreCase(c.getNombre()) && categorias.existsByNombreIgnoreCase(n))
            throw new ConflictoException("Ya existe una categoría con ese nombre");
        c.setNombre(n);
        return new NombreDTO(c.getId(), c.getNombre());
    }

    @Transactional
    public void eliminarCategoria(Integer id) {
        Categoria c = categorias.findById(id).orElseThrow(() -> new NoEncontradoException("Categoría no encontrada"));
        if (procedimientos.existsByCategoriaId(id)) throw new ConflictoException("No se puede eliminar: tiene procedimientos asociados");
        categorias.delete(c);
    }

    // ---------- Oficinas ----------

    @Transactional
    public NombreDTO crearOficina(String nombre) {
        String n = nombreValido(nombre, 120);
        if (oficinas.existsByNombreIgnoreCase(n)) throw new ConflictoException("Ya existe una oficina con ese nombre");
        Oficina o = new Oficina();
        o.setNombre(n);
        o = oficinas.save(o);
        return new NombreDTO(o.getId(), o.getNombre());
    }

    @Transactional
    public NombreDTO renombrarOficina(Integer id, String nombre) {
        Oficina o = oficinas.findById(id).orElseThrow(() -> new NoEncontradoException("Oficina no encontrada"));
        String n = nombreValido(nombre, 120);
        if (!n.equalsIgnoreCase(o.getNombre()) && oficinas.existsByNombreIgnoreCase(n))
            throw new ConflictoException("Ya existe una oficina con ese nombre");
        o.setNombre(n);
        return new NombreDTO(o.getId(), o.getNombre());
    }

    @Transactional
    public void eliminarOficina(Integer id) {
        Oficina o = oficinas.findById(id).orElseThrow(() -> new NoEncontradoException("Oficina no encontrada"));
        if (procedimientos.existsByOficinaId(id) || !usuarios.findByOficinaId(id).isEmpty())
            throw new ConflictoException("No se puede eliminar: tiene procedimientos o personal asociado");
        oficinas.delete(o);
    }

    // ---------- Procedimientos y requisitos ----------

    @Transactional(readOnly = true)
    public List<ProcedimientoDTO> listarProcedimientos() {
        return procedimientos.findAllByOrderByNombre().stream().map(Mapeo::procedimiento).toList();
    }

    private void llenar(Procedimiento p, ProcedimientoRequest r, boolean nuevo) {
        List<String> errores = new ArrayList<>();
        if (r == null) throw new ValidacionException("Faltan los datos del procedimiento");
        String nombre = r.nombre() == null ? "" : r.nombre().trim();
        if (nombre.length() < 5 || nombre.length() > 200) errores.add("El nombre debe tener de 5 a 200 caracteres");
        if (r.costo() == null || r.costo().signum() < 0 || r.costo().compareTo(new BigDecimal("999999")) > 0)
            errores.add("El costo debe ser un número mayor o igual a 0");
        if (r.plazoDias() == null || r.plazoDias() < 1 || r.plazoDias() > 365) errores.add("El plazo debe estar entre 1 y 365 días");
        Categoria cat = r.categoriaId() == null ? null : categorias.findById(r.categoriaId()).orElse(null);
        if (cat == null) errores.add("Elige una categoría válida");
        Oficina ofi = r.oficinaId() == null ? null : oficinas.findById(r.oficinaId()).orElse(null);
        if (ofi == null) errores.add("Elige una oficina válida");
        Set<String> reqs = new LinkedHashSet<>();
        if (r.requisitos() != null) for (String x : r.requisitos()) if (x != null && !x.isBlank()) reqs.add(x.trim());
        if (reqs.isEmpty()) errores.add("Agrega al menos un requisito");
        for (String x : reqs) if (x.length() > 200) errores.add("Un requisito pasa de 200 caracteres");
        if (!errores.isEmpty()) throw new ValidacionException(errores);

        boolean cambioNombre = nuevo || !nombre.equalsIgnoreCase(p.getNombre()) || !cat.getId().equals(p.getCategoria().getId());
        if (cambioNombre && procedimientos.existsByCategoriaIdAndNombreIgnoreCase(cat.getId(), nombre))
            throw new ConflictoException("Ya existe ese procedimiento en la categoría elegida");

        p.setNombre(nombre);
        p.setCosto(r.costo());
        p.setPlazoDias(r.plazoDias());
        p.setCategoria(cat);
        p.setOficina(ofi);
        p.setActivo(r.activo() == null || r.activo());

        // Requisitos: se agregan los nuevos y se quitan los que ya no están, salvo que el procedimiento ya tenga trámites
        boolean conTramites = p.getId() != null && tramites.existsByProcedimientoId(p.getId());
        List<Requisito> actuales = new ArrayList<>(p.getRequisitos());
        for (Requisito q : actuales) {
            if (!reqs.contains(q.getDescripcion())) {
                if (conTramites) throw new ConflictoException("No se pueden quitar requisitos de un procedimiento que ya tiene trámites. Desactívalo y crea uno nuevo.");
                p.getRequisitos().remove(q);
            }
        }
        Set<String> existentes = new LinkedHashSet<>();
        p.getRequisitos().forEach(q -> existentes.add(q.getDescripcion()));
        for (String x : reqs) {
            if (existentes.contains(x)) continue;
            Requisito q = new Requisito();
            q.setProcedimiento(p);
            q.setDescripcion(x);
            q.setObligatorio(true);
            p.getRequisitos().add(q);
        }
    }

    @Transactional
    public ProcedimientoDTO crearProcedimiento(ProcedimientoRequest r) {
        Procedimiento p = new Procedimiento();
        llenar(p, r, true);
        return Mapeo.procedimiento(procedimientos.save(p));
    }

    @Transactional
    public ProcedimientoDTO actualizarProcedimiento(Integer id, ProcedimientoRequest r) {
        Procedimiento p = procedimientos.findById(id).orElseThrow(() -> new NoEncontradoException("Procedimiento no encontrado"));
        llenar(p, r, false);
        return Mapeo.procedimiento(procedimientos.save(p));
    }

    @Transactional
    public ProcedimientoDTO activarProcedimiento(Integer id, boolean activo) {
        Procedimiento p = procedimientos.findById(id).orElseThrow(() -> new NoEncontradoException("Procedimiento no encontrado"));
        p.setActivo(activo);
        return Mapeo.procedimiento(p);
    }

    // ---------- Personal (oficina y administradores) ----------

    @Transactional(readOnly = true)
    public List<UsuarioDTO> listarPersonal() {
        return usuarios.findByRolInOrderByNombres(List.of("OFICINA", "ADMIN")).stream().map(Mapeo::usuario).toList();
    }

    @Transactional
    public UsuarioDTO crearPersonal(PersonalRequest r) {
        List<String> errores = new ArrayList<>();
        if (r == null) throw new ValidacionException("Faltan los datos del personal");
        String codigo = r.codigo() == null ? "" : r.codigo().trim();
        String nombres = r.nombres() == null ? "" : r.nombres().trim();
        String correo = r.correo() == null ? "" : r.correo().trim();
        String rol = r.rol() == null ? "OFICINA" : r.rol().trim();
        if (!AutenticacionServicio.CODIGO.matcher(codigo).matches()) errores.add("El código o DNI debe tener de 6 a 11 dígitos");
        if (nombres.length() < 5) errores.add("Escribe los nombres y apellidos completos");
        if (nombres.length() > AutenticacionServicio.MAX_NOMBRES) errores.add("Los nombres no pueden pasar de 150 caracteres");
        if (!AutenticacionServicio.CORREO.matcher(correo).matches()) errores.add("Escribe un correo electrónico válido");
        if (correo.length() > AutenticacionServicio.MAX_CORREO) errores.add("El correo no puede pasar de 120 caracteres");
        if (r.clave() == null || r.clave().length() < 8) errores.add("La contraseña debe tener al menos 8 caracteres");
        else if (r.clave().getBytes(StandardCharsets.UTF_8).length > AutenticacionServicio.MAX_BYTES_CLAVE)
            errores.add("La contraseña es demasiado larga (máximo 72)");
        if (!rol.equals("OFICINA") && !rol.equals("ADMIN")) errores.add("El rol debe ser OFICINA o ADMIN");
        Oficina oficina = null;
        if (rol.equals("OFICINA")) {
            oficina = r.oficinaId() == null ? null : oficinas.findById(r.oficinaId()).orElse(null);
            if (oficina == null) errores.add("El personal de oficina necesita una oficina válida");
        }
        if (!errores.isEmpty()) throw new ValidacionException(errores);
        if (usuarios.existsByCodigo(codigo)) throw new ConflictoException("Ya existe una cuenta con ese código");
        if (usuarios.existsByCorreoIgnoreCase(correo)) throw new ConflictoException("Ya existe una cuenta con ese correo");

        Usuario u = new Usuario();
        u.setCodigo(codigo);
        u.setTipoDocumento("DNI");
        u.setNombres(nombres);
        u.setCorreo(correo);
        u.setRol(rol);
        u.setOficina(oficina);
        u.setClaveHash(encoder.encode(r.clave()));
        return Mapeo.usuario(usuarios.save(u));
    }

    @Transactional
    public UsuarioDTO activarPersonal(Integer id, boolean activo, String codigoQuienPide) {
        Usuario u = usuarios.findById(id).orElseThrow(() -> new NoEncontradoException("Usuario no encontrado"));
        if (u.getRol().equals("USUARIO")) throw new NoEncontradoException("Usuario no encontrado");
        if (!activo && u.getCodigo().equals(codigoQuienPide)) throw new ConflictoException("No puedes desactivar tu propia cuenta");
        u.setActivo(activo);
        return Mapeo.usuario(u);
    }
}
