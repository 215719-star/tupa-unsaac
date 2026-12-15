package pe.edu.unsaac.tupa.servicios;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import pe.edu.unsaac.tupa.dto.ArchivoDescarga;
import pe.edu.unsaac.tupa.dto.NuevoTramite;
import pe.edu.unsaac.tupa.dto.TramiteDTO;
import pe.edu.unsaac.tupa.entidades.Carrera;
import pe.edu.unsaac.tupa.entidades.Documento;
import pe.edu.unsaac.tupa.entidades.Facultad;
import pe.edu.unsaac.tupa.entidades.Historial;
import pe.edu.unsaac.tupa.entidades.Notificacion;
import pe.edu.unsaac.tupa.entidades.Procedimiento;
import pe.edu.unsaac.tupa.entidades.Requisito;
import pe.edu.unsaac.tupa.entidades.Tramite;
import pe.edu.unsaac.tupa.entidades.Usuario;
import pe.edu.unsaac.tupa.excepciones.ConflictoException;
import pe.edu.unsaac.tupa.excepciones.CredencialesException;
import pe.edu.unsaac.tupa.excepciones.NoEncontradoException;
import pe.edu.unsaac.tupa.excepciones.ValidacionException;
import pe.edu.unsaac.tupa.repositorios.CarreraRepositorio;
import pe.edu.unsaac.tupa.repositorios.DocumentoRepositorio;
import pe.edu.unsaac.tupa.repositorios.FacultadRepositorio;
import pe.edu.unsaac.tupa.repositorios.NotificacionRepositorio;
import pe.edu.unsaac.tupa.repositorios.ProcedimientoRepositorio;
import pe.edu.unsaac.tupa.repositorios.TramiteRepositorio;
import pe.edu.unsaac.tupa.repositorios.UsuarioRepositorio;

/**
 * Reglas del trámite: registro con documentos, seguimiento, revisión por la oficina
 * (validar u observar documentos), aprobación y finalización. Genera historial y notificaciones.
 */
@Service
public class TramiteServicio {

    public static final List<String> ESTADOS = List.of("Registrado", "En revisión", "Observado", "Aprobado", "Finalizado");
    static final List<String> TIPOS_DOCUMENTO = List.of("Solicitud", "Carta", "Oficio", "Informe");
    private static final Pattern CLAVE_PAGO = Pattern.compile("^[0-9]{4,10}$");

    private final TramiteRepositorio tramites;
    private final UsuarioRepositorio usuarios;
    private final ProcedimientoRepositorio procedimientos;
    private final FacultadRepositorio facultades;
    private final CarreraRepositorio carreras;
    private final DocumentoRepositorio documentos;
    private final NotificacionRepositorio notificaciones;
    private final ArchivoServicio archivos;

    public TramiteServicio(TramiteRepositorio tramites, UsuarioRepositorio usuarios, ProcedimientoRepositorio procedimientos,
                           FacultadRepositorio facultades, CarreraRepositorio carreras, DocumentoRepositorio documentos,
                           NotificacionRepositorio notificaciones, ArchivoServicio archivos) {
        this.tramites = tramites;
        this.usuarios = usuarios;
        this.procedimientos = procedimientos;
        this.facultades = facultades;
        this.carreras = carreras;
        this.documentos = documentos;
        this.notificaciones = notificaciones;
        this.archivos = archivos;
    }

    // ---------- Ayudas ----------

    private Usuario usuario(String codigo) {
        return usuarios.findByCodigo(codigo).orElseThrow(CredencialesException::new);
    }

    private static boolean esPersonal(Usuario u) {
        return "OFICINA".equals(u.getRol()) || "ADMIN".equals(u.getRol());
    }

    /** RF-17: el usuario ve solo lo suyo; la oficina ve los trámites de sus procedimientos; el administrador ve todo. */
    private static boolean puedeVer(Tramite t, Usuario u) {
        if (t.getUsuario().getId().equals(u.getId())) return true;
        if ("ADMIN".equals(u.getRol())) return true;
        return "OFICINA".equals(u.getRol()) && u.getOficina() != null
                && u.getOficina().getId().equals(t.getProcedimiento().getOficina().getId());
    }

    private Tramite obtener(Integer id) {
        return tramites.findById(id).orElseThrow(() -> new NoEncontradoException("Trámite no encontrado"));
    }

    private Tramite paraGestionar(Integer id, Usuario u) {
        Tramite t = obtener(id);
        if (!esPersonal(u) || !puedeVer(t, u)) throw new NoEncontradoException("Trámite no encontrado");
        return t;
    }

    private void historial(Tramite t, Usuario autor, String detalle) {
        Historial h = new Historial();
        h.setTramite(t);
        h.setUsuario(autor);
        h.setEstado(t.getEstado());
        h.setDetalle(detalle);
        t.getHistorial().add(h);
    }

    private void notificar(Tramite t, String mensaje) {
        Notificacion n = new Notificacion();
        n.setUsuario(t.getUsuario());
        n.setTramite(t);
        n.setMensaje(mensaje);
        notificaciones.save(n);
    }

    private static boolean hayObservados(Tramite t) {
        return t.getDocumentos().stream().anyMatch(d -> "Observado".equals(d.getEstado()));
    }

    private void pasarARevision(Tramite t, Usuario autor) {
        t.setEstado("En revisión");
        historial(t, autor, "En revisión en " + t.getProcedimiento().getOficina().getNombre());
        notificar(t, "Tu expediente " + t.getCodigo() + " cambió a: En revisión.");
    }

    // ---------- Registro (RF-03, RF-04, RF-05, RF-13, RF-14) ----------

    @Transactional
    public TramiteDTO registrar(String codigoUsuario, NuevoTramite n) {
        Usuario u = usuario(codigoUsuario);
        if (!"USUARIO".equals(u.getRol()))
            throw new ConflictoException("Solo los usuarios solicitantes pueden registrar trámites");
        if (n == null || n.procedimientoId() == null) throw new ValidacionException("Elige el trámite que vas a realizar");
        Procedimiento p = procedimientos.findById(n.procedimientoId())
                .orElseThrow(() -> new NoEncontradoException("Procedimiento no encontrado"));
        if (!p.isActivo()) throw new ConflictoException("Ese procedimiento no está disponible");

        List<String> errores = new ArrayList<>();
        String tipo = n.tipoDocumento() == null || n.tipoDocumento().isBlank() ? "Solicitud" : n.tipoDocumento().trim();
        if (!TIPOS_DOCUMENTO.contains(tipo)) errores.add("Tipo de documento no válido");
        String numero = n.numeroDocumento() == null || n.numeroDocumento().isBlank() ? null : n.numeroDocumento().trim();
        if (numero != null && numero.length() > 40) errores.add("El número de documento es demasiado largo");
        String aclaracion = n.aclaracion() == null ? "" : n.aclaracion().trim();
        if (aclaracion.length() < 10 || aclaracion.length() > 180)
            errores.add("Aclara tu petición e indica el destino del documento (de 10 a 180 caracteres)");

        // RF-14: la clave de pago solo se pide si el trámite tiene costo
        boolean conCosto = p.getCosto().signum() > 0;
        String clave = n.clavePago() == null ? "" : n.clavePago().trim();
        if (conCosto && !CLAVE_PAGO.matcher(clave).matches())
            errores.add("Ingresa la clave de pago que figura en tu voucher (solo números, de 4 a 10 dígitos)");

        if (n.telefono() != null && !n.telefono().isBlank() && !AutenticacionServicio.TELEFONO.matcher(n.telefono().trim()).matches())
            errores.add("El teléfono móvil debe tener 9 dígitos");
        String correo = n.correo() == null || n.correo().isBlank() ? null : n.correo().trim();
        if (correo != null && !AutenticacionServicio.CORREO.matcher(correo).matches())
            errores.add("Escribe un correo electrónico válido");
        if (correo != null && correo.length() > AutenticacionServicio.MAX_CORREO)
            errores.add("El correo no puede pasar de 120 caracteres");
        if (n.direccion() != null && n.direccion().trim().length() > 200)
            errores.add("La dirección no puede pasar de 200 caracteres");
        if (correo != null && !correo.equalsIgnoreCase(u.getCorreo()) && usuarios.existsByCorreoIgnoreCase(correo))
            errores.add("Ese correo ya está usado por otra cuenta");

        // Un archivo por requisito (RF-03) con formato y tamaño válidos (RF-04)
        List<Integer> ids = n.requisitoIds() == null ? List.of() : n.requisitoIds();
        List<MultipartFile> files = n.archivos() == null ? List.of() : n.archivos();
        if (ids.size() != files.size()) errores.add("Cada archivo debe indicar a qué requisito corresponde");
        List<Requisito> reqs = p.getRequisitos();
        Set<Integer> idsValidos = new HashSet<>();
        reqs.forEach(r -> idsValidos.add(r.getId()));
        long total = 0;
        if (ids.size() == files.size()) {
            for (Requisito r : reqs) {
                int pos = ids.indexOf(r.getId());
                if (pos < 0) {
                    if (r.isObligatorio()) errores.add("Falta adjuntar: " + r.getDescripcion() + ". Sin documentos el trámite no será atendido.");
                    continue;
                }
                String err = ArchivoServicio.validar(files.get(pos));
                if (err != null) errores.add(r.getDescripcion() + ": " + err);
                else total += files.get(pos).getSize();
            }
            for (Integer id : ids) if (!idsValidos.contains(id)) errores.add("Hay un archivo que no corresponde a este trámite");
        }
        if (total > ArchivoServicio.MAX_BYTES) errores.add("Los archivos superan el máximo de 50 MB en total");

        Facultad facultad = null;
        Carrera carrera = null;
        if (n.facultadId() != null) {
            facultad = facultades.findById(n.facultadId()).orElse(null);
            if (facultad == null) errores.add("La facultad elegida no existe");
        }
        if (n.carreraId() != null) {
            carrera = carreras.findById(n.carreraId()).orElse(null);
            if (carrera == null || (facultad != null && !carrera.getFacultad().getId().equals(facultad.getId())))
                errores.add("La carrera no pertenece a la facultad elegida");
        }
        if (!errores.isEmpty()) throw new ValidacionException(errores);

        // Datos de contacto: se actualizan en la cuenta del usuario
        if (n.telefono() != null && !n.telefono().isBlank()) u.setTelefono(n.telefono().trim());
        if (n.direccion() != null && !n.direccion().isBlank()) u.setDireccion(n.direccion().trim());
        if (correo != null) u.setCorreo(correo);
        if (facultad != null) u.setFacultad(facultad);
        if (carrera != null) u.setCarrera(carrera);

        Tramite t = new Tramite();
        t.setCodigo("TMP" + UUID.randomUUID().toString().replace("-", "").substring(0, 12));
        t.setUsuario(u);
        t.setProcedimiento(p);
        t.setTipoDocumento(tipo);
        t.setNumeroDocumento(numero);
        t.setAsunto(p.getNombre());
        t.setAclaracion(aclaracion);
        t.setClavePago(conCosto ? clave : null);
        t.setEstado("Registrado");
        t = tramites.save(t);
        // RF-05: código de expediente único a partir del número del trámite (EXP-2026-0001)
        t.setCodigo(String.format("EXP-%d-%04d", LocalDateTime.now().getYear(), t.getId()));

        for (Requisito r : reqs) {
            int pos = ids.indexOf(r.getId());
            if (pos < 0) continue;
            MultipartFile f = files.get(pos);
            Documento d = new Documento();
            d.setTramite(t);
            d.setRequisito(r);
            d.setNombreArchivo(ArchivoServicio.limpiarNombre(f.getOriginalFilename()));
            d.setRutaArchivo(archivos.guardar(f));
            d.setTamanoBytes(f.getSize());
            d.setEstado("Pendiente");
            t.getDocumentos().add(d);
        }
        historial(t, u, "Trámite registrado");
        notificar(t, "Tu expediente " + t.getCodigo() + " fue registrado correctamente.");
        return Mapeo.tramite(tramites.save(t));
    }

    // ---------- Consultas (RF-06, RF-09, RF-17) ----------

    @Transactional(readOnly = true)
    public List<TramiteDTO> mis(String codigoUsuario) {
        return tramites.findByUsuarioIdOrderByIdDesc(usuario(codigoUsuario).getId()).stream().map(Mapeo::tramite).toList();
    }

    @Transactional(readOnly = true)
    public TramiteDTO seguimiento(String codigoExpediente, String codigoUsuario) {
        Usuario u = usuario(codigoUsuario);
        String cod = codigoExpediente == null ? "" : codigoExpediente.trim().toUpperCase(Locale.ROOT);
        Tramite t = tramites.findByCodigo(cod).orElse(null);
        // Si el expediente es de otra persona se responde igual que si no existiera
        if (t == null || !puedeVer(t, u))
            throw new NoEncontradoException("No se encontró el expediente " + cod + ". Revisa que tenga el formato EXP-2026-0001.");
        return Mapeo.tramite(t);
    }

    @Transactional(readOnly = true)
    public List<TramiteDTO> bandeja(String codigoUsuario, String estado) {
        Usuario u = usuario(codigoUsuario);
        if (!esPersonal(u)) throw new NoEncontradoException("Recurso no encontrado");
        List<Tramite> lista = "ADMIN".equals(u.getRol()) || u.getOficina() == null
                ? tramites.findAllByOrderByIdDesc()
                : tramites.findByProcedimientoOficinaIdOrderByIdDesc(u.getOficina().getId());
        return lista.stream()
                .filter(t -> estado == null || estado.isBlank() || t.getEstado().equals(estado))
                .map(Mapeo::tramite).toList();
    }

    // ---------- Revisión por la oficina (RF-08, RF-15, RF-16) ----------

    private Documento documentoParaRevisar(Integer id, Usuario u) {
        Documento d = documentos.findById(id).orElseThrow(() -> new NoEncontradoException("Documento no encontrado"));
        Tramite t = paraGestionar(d.getTramite().getId(), u);
        if ("Aprobado".equals(t.getEstado()) || "Finalizado".equals(t.getEstado()))
            throw new ConflictoException("El trámite ya fue aprobado: no se pueden revisar más documentos");
        return d;
    }

    @Transactional
    public TramiteDTO validarDocumento(Integer documentoId, String codigoUsuario) {
        Usuario u = usuario(codigoUsuario);
        Documento d = documentoParaRevisar(documentoId, u);
        Tramite t = d.getTramite();
        d.setEstado("Validado");
        d.setObservacion(null);
        historial(t, u, "Documento validado: " + Mapeo.nombreDocumento(d));
        if (("Registrado".equals(t.getEstado()) || "Observado".equals(t.getEstado())) && !hayObservados(t)) pasarARevision(t, u);
        return Mapeo.tramite(tramites.save(t));
    }

    @Transactional
    public TramiteDTO observarDocumento(Integer documentoId, String motivo, String codigoUsuario) {
        Usuario u = usuario(codigoUsuario);
        Documento d = documentoParaRevisar(documentoId, u);
        String m = motivo == null ? "" : motivo.trim();
        if (m.length() < 5) throw new ValidacionException("Escribe el motivo de la observación (mínimo 5 caracteres)");
        if (m.length() > 300) throw new ValidacionException("El motivo no puede pasar de 300 caracteres");
        Tramite t = d.getTramite();
        d.setEstado("Observado");
        d.setObservacion(m);
        t.setEstado("Observado");
        historial(t, u, "Observado: " + Mapeo.nombreDocumento(d));
        notificar(t, "Tu expediente " + t.getCodigo() + " tiene un documento observado: " + Mapeo.nombreDocumento(d) + ". Revisa el motivo y súbelo de nuevo.");
        return Mapeo.tramite(tramites.save(t));
    }

    /** Aprobar exige todos los documentos validados; finalizar exige estar aprobado (RF-17). */
    @Transactional
    public TramiteDTO cambiarEstado(Integer tramiteId, String nuevo, String codigoUsuario) {
        Usuario u = usuario(codigoUsuario);
        Tramite t = paraGestionar(tramiteId, u);
        if ("Aprobado".equals(nuevo)) {
            if ("Aprobado".equals(t.getEstado()) || "Finalizado".equals(t.getEstado())) throw new ConflictoException("El trámite ya está aprobado");
            if (!t.getDocumentos().stream().allMatch(d -> "Validado".equals(d.getEstado())))
                throw new ConflictoException("Todos los documentos deben estar validados para aprobar");
            t.setEstado("Aprobado");
            historial(t, u, "Aprobado");
        } else if ("Finalizado".equals(nuevo)) {
            if (!"Aprobado".equals(t.getEstado())) throw new ConflictoException("Primero debes aprobar el trámite para finalizarlo");
            t.setEstado("Finalizado");
            historial(t, u, "Finalizado: documento listo para recoger");
        } else {
            throw new ValidacionException("Solo se puede cambiar el estado a Aprobado o Finalizado");
        }
        notificar(t, "Tu expediente " + t.getCodigo() + " cambió a: " + nuevo + ".");
        return Mapeo.tramite(tramites.save(t));
    }

    // ---------- Subsanar documento observado (RF-16) ----------

    @Transactional
    public TramiteDTO subsanar(Integer documentoId, MultipartFile archivo, String codigoUsuario) {
        Usuario u = usuario(codigoUsuario);
        Documento d = documentos.findById(documentoId).orElseThrow(() -> new NoEncontradoException("Documento no encontrado"));
        Tramite t = d.getTramite();
        if (!t.getUsuario().getId().equals(u.getId())) throw new NoEncontradoException("Documento no encontrado");
        if (!"Observado".equals(d.getEstado())) throw new ConflictoException("Solo se pueden volver a subir los documentos observados");
        String err = ArchivoServicio.validar(archivo);
        if (err != null) throw new ValidacionException(err);
        // RF-04: el máximo es del trámite completo, no de cada archivo
        long total = archivo.getSize()
                + t.getDocumentos().stream().filter(x -> x != d).mapToLong(Documento::getTamanoBytes).sum();
        if (total > ArchivoServicio.MAX_BYTES) throw new ValidacionException("Los archivos superan el máximo de 50 MB en total");

        String anterior = d.getRutaArchivo();
        d.setNombreArchivo(ArchivoServicio.limpiarNombre(archivo.getOriginalFilename()));
        d.setRutaArchivo(archivos.guardar(archivo));
        d.setTamanoBytes(archivo.getSize());
        d.setEstado("Pendiente");
        d.setObservacion(null);
        d.setSubidoEn(LocalDateTime.now());
        archivos.borrar(anterior);
        historial(t, u, "Documento corregido: " + Mapeo.nombreDocumento(d));
        if (!hayObservados(t)) pasarARevision(t, u);
        return Mapeo.tramite(tramites.save(t));
    }

    // ---------- Descarga (RF-15) ----------

    @Transactional(readOnly = true)
    public ArchivoDescarga archivo(Integer documentoId, String codigoUsuario) {
        Usuario u = usuario(codigoUsuario);
        Documento d = documentos.findById(documentoId).orElseThrow(() -> new NoEncontradoException("Documento no encontrado"));
        if (!puedeVer(d.getTramite(), u)) throw new NoEncontradoException("Documento no encontrado");
        return new ArchivoDescarga(d.getNombreArchivo(), archivos.leer(d.getRutaArchivo()));
    }
}
