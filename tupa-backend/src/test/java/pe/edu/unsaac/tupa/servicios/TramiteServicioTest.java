package pe.edu.unsaac.tupa.servicios;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import pe.edu.unsaac.tupa.dto.NuevoTramite;
import pe.edu.unsaac.tupa.dto.TramiteDTO;
import pe.edu.unsaac.tupa.entidades.Documento;
import pe.edu.unsaac.tupa.entidades.Notificacion;
import pe.edu.unsaac.tupa.entidades.Oficina;
import pe.edu.unsaac.tupa.entidades.Procedimiento;
import pe.edu.unsaac.tupa.entidades.Tramite;
import pe.edu.unsaac.tupa.entidades.Usuario;
import pe.edu.unsaac.tupa.excepciones.ConflictoException;
import pe.edu.unsaac.tupa.excepciones.NoEncontradoException;
import pe.edu.unsaac.tupa.excepciones.ValidacionException;
import pe.edu.unsaac.tupa.repositorios.CarreraRepositorio;
import pe.edu.unsaac.tupa.repositorios.DocumentoRepositorio;
import pe.edu.unsaac.tupa.repositorios.FacultadRepositorio;
import pe.edu.unsaac.tupa.repositorios.NotificacionRepositorio;
import pe.edu.unsaac.tupa.repositorios.ProcedimientoRepositorio;
import pe.edu.unsaac.tupa.repositorios.TramiteRepositorio;
import pe.edu.unsaac.tupa.repositorios.UsuarioRepositorio;

// Pruebas de las reglas del trámite con Mockito: los repositorios son simulados, no se usa MySQL
@ExtendWith(MockitoExtension.class)
class TramiteServicioTest {

    @Mock TramiteRepositorio tramites;
    @Mock UsuarioRepositorio usuarios;
    @Mock ProcedimientoRepositorio procedimientos;
    @Mock FacultadRepositorio facultades;
    @Mock CarreraRepositorio carreras;
    @Mock DocumentoRepositorio documentos;
    @Mock NotificacionRepositorio notificaciones;
    @Mock ArchivoServicio archivos;
    @InjectMocks TramiteServicio servicio;

    Oficina escuela = Datos.oficina(1, "Dirección de Escuela");
    Oficina registro = Datos.oficina(3, "Registro Académico");
    Usuario alumno = Datos.usuario(10, "215719", "USUARIO", null);
    Usuario otroAlumno = Datos.usuario(11, "210369", "USUARIO", null);
    Usuario personal = Datos.usuario(20, "20000001", "OFICINA", escuela);
    Usuario personalOtraOficina = Datos.usuario(21, "20000003", "OFICINA", registro);

    MockMultipartFile pdf(String nombre) {
        return new MockMultipartFile("archivos", nombre, "application/pdf", "contenido".getBytes());
    }

    NuevoTramite pedido(String clavePago, String aclaracion, List<Integer> ids, List<org.springframework.web.multipart.MultipartFile> files) {
        return new NuevoTramite(1, "Solicitud", null, aclaracion, clavePago, "987654321", null, null, null, null, ids, files);
    }

    @BeforeEach
    void usuarioAutenticado() {
        org.mockito.Mockito.lenient().when(usuarios.findByCodigo("215719")).thenReturn(Optional.of(alumno));
        org.mockito.Mockito.lenient().when(usuarios.findByCodigo("210369")).thenReturn(Optional.of(otroAlumno));
        org.mockito.Mockito.lenient().when(usuarios.findByCodigo("20000001")).thenReturn(Optional.of(personal));
        org.mockito.Mockito.lenient().when(usuarios.findByCodigo("20000003")).thenReturn(Optional.of(personalOtraOficina));
    }

    // ===== RF-03, RF-05: registrar =====

    @Test
    @DisplayName("registrar con datos válidos genera el código EXP-aaaa-nnnn, guarda un documento por requisito y notifica")
    void registrarConDatosValidos() {
        Procedimiento p = Datos.procedimiento(1, "10.00", escuela);
        when(procedimientos.findById(1)).thenReturn(Optional.of(p));
        when(tramites.save(any(Tramite.class))).thenAnswer(i -> {
            Tramite t = i.getArgument(0);
            if (t.getId() == null) t.setId(7);
            return t;
        });
        when(archivos.guardar(any())).thenReturn("guardado.pdf");

        TramiteDTO dto = servicio.registrar("215719", pedido("49625", "Para la Dirección de Escuela, para postular a prácticas",
                List.of(1, 2, 3), List.of(pdf("a.pdf"), pdf("b.pdf"), pdf("c.pdf"))));

        assertThat(dto.codigo()).isEqualTo(String.format("EXP-%d-0007", LocalDateTime.now().getYear()));
        assertThat(dto.estado()).isEqualTo("Registrado");
        assertThat(dto.documentos()).hasSize(3);
        assertThat(dto.historial()).extracting("detalle").containsExactly("Trámite registrado");
        ArgumentCaptor<Notificacion> captor = ArgumentCaptor.forClass(Notificacion.class);
        verify(notificaciones).save(captor.capture());
        assertThat(captor.getValue().getMensaje()).contains("fue registrado correctamente");
    }

    @Test
    @DisplayName("registrar un trámite con costo sin clave de pago lanza ValidacionException (RF-14)")
    void registrarSinClaveDePago() {
        Procedimiento p = Datos.procedimiento(1, "10.00", escuela);
        when(procedimientos.findById(1)).thenReturn(Optional.of(p));

        ValidacionException e = assertThrows(ValidacionException.class, () -> servicio.registrar("215719",
                pedido("", "Para la Dirección de Escuela, para postular a prácticas",
                        List.of(1, 2, 3), List.of(pdf("a.pdf"), pdf("b.pdf"), pdf("c.pdf")))));

        assertThat(e.getErrores()).anyMatch(m -> m.contains("clave de pago"));
        verify(tramites, never()).save(any());
    }

    @Test
    @DisplayName("registrar un trámite exonerado no pide clave de pago (RF-14)")
    void registrarExoneradoSinClave() {
        Procedimiento p = Datos.procedimiento(1, "0.00", escuela);
        when(procedimientos.findById(1)).thenReturn(Optional.of(p));
        when(tramites.save(any(Tramite.class))).thenAnswer(i -> {
            Tramite t = i.getArgument(0);
            if (t.getId() == null) t.setId(8);
            return t;
        });
        when(archivos.guardar(any())).thenReturn("guardado.pdf");

        TramiteDTO dto = servicio.registrar("215719", pedido(null, "Información para mi proyecto de curso",
                List.of(1, 2, 3), List.of(pdf("a.pdf"), pdf("b.pdf"), pdf("c.pdf"))));

        assertThat(dto.clavePago()).isNull();
    }

    @Test
    @DisplayName("registrar con un archivo .exe o con un requisito sin archivo lanza ValidacionException (RF-04)")
    void registrarConArchivoInvalidoOFaltante() {
        Procedimiento p = Datos.procedimiento(1, "10.00", escuela);
        when(procedimientos.findById(1)).thenReturn(Optional.of(p));
        MockMultipartFile exe = new MockMultipartFile("archivos", "virus.exe", "application/octet-stream", "x".getBytes());

        ValidacionException e = assertThrows(ValidacionException.class, () -> servicio.registrar("215719",
                pedido("49625", "Para la Dirección de Escuela, para postular a prácticas", List.of(1), List.of(exe))));

        assertThat(e.getErrores()).anyMatch(m -> m.contains("no es un formato permitido"));
        assertThat(e.getErrores()).anyMatch(m -> m.contains("Falta adjuntar: Copia de DNI"));
        assertThat(e.getErrores()).anyMatch(m -> m.contains("Falta adjuntar: Voucher de pago"));
    }

    @Test
    @DisplayName("el personal de oficina no puede registrar trámites")
    void personalNoRegistra() {
        assertThrows(ConflictoException.class, () -> servicio.registrar("20000001", pedido("49625", "x", List.of(), List.of())));
    }

    // ===== RF-06, RF-17: seguimiento y privacidad =====

    @Test
    @DisplayName("un usuario no puede consultar el expediente de otra persona (RF-17)")
    void seguimientoDeOtroUsuario() {
        Tramite t = Datos.tramite(1, alumno, Datos.procedimiento(1, "10.00", escuela), "Registrado", "Pendiente");
        when(tramites.findByCodigo("EXP-2026-0001")).thenReturn(Optional.of(t));

        assertThrows(NoEncontradoException.class, () -> servicio.seguimiento("exp-2026-0001", "210369"));
    }

    @Test
    @DisplayName("el dueño sí consulta su expediente aunque escriba el código en minúsculas")
    void seguimientoDelDueno() {
        Tramite t = Datos.tramite(1, alumno, Datos.procedimiento(1, "10.00", escuela), "Registrado", "Pendiente");
        when(tramites.findByCodigo("EXP-2026-0001")).thenReturn(Optional.of(t));

        assertThat(servicio.seguimiento("exp-2026-0001", "215719").codigo()).isEqualTo("EXP-2026-0001");
    }

    @Test
    @DisplayName("la bandeja de una oficina solo trae los trámites de sus procedimientos y filtra por estado (RF-09)")
    void bandejaPorOficinaYEstado() {
        Procedimiento p = Datos.procedimiento(1, "10.00", escuela);
        Tramite a = Datos.tramite(1, alumno, p, "Registrado", "Pendiente");
        Tramite b = Datos.tramite(2, alumno, p, "Observado", "Pendiente");
        when(tramites.findByProcedimientoOficinaIdOrderByIdDesc(1)).thenReturn(List.of(b, a));

        assertThat(servicio.bandeja("20000001", "Observado")).extracting("codigo").containsExactly("EXP-2026-0002");
        assertThat(servicio.bandeja("20000001", null)).hasSize(2);
    }

    @Test
    @DisplayName("un usuario común no puede abrir la bandeja")
    void bandejaProhibidaParaUsuario() {
        assertThrows(NoEncontradoException.class, () -> servicio.bandeja("215719", null));
    }

    // ===== RF-08, RF-16: revisar documentos =====

    @Test
    @DisplayName("observar un documento sin motivo suficiente lanza ValidacionException")
    void observarSinMotivo() {
        Tramite t = Datos.tramite(1, alumno, Datos.procedimiento(1, "10.00", escuela), "Registrado", "Pendiente");
        Documento d = t.getDocumentos().get(0);
        when(documentos.findById(d.getId())).thenReturn(Optional.of(d));
        when(tramites.findById(1)).thenReturn(Optional.of(t));

        assertThrows(ValidacionException.class, () -> servicio.observarDocumento(d.getId(), "no", "20000001"));
        assertThat(d.getEstado()).isEqualTo("Pendiente");
    }

    @Test
    @DisplayName("observar un documento deja el trámite Observado y avisa al usuario")
    void observarDocumento() {
        Tramite t = Datos.tramite(1, alumno, Datos.procedimiento(1, "10.00", escuela), "En revisión", "Pendiente");
        Documento d = t.getDocumentos().get(1);
        when(documentos.findById(d.getId())).thenReturn(Optional.of(d));
        when(tramites.findById(1)).thenReturn(Optional.of(t));
        when(tramites.save(t)).thenReturn(t);

        TramiteDTO dto = servicio.observarDocumento(d.getId(), "La copia no es legible. Súbela de nuevo.", "20000001");

        assertThat(dto.estado()).isEqualTo("Observado");
        assertThat(d.getEstado()).isEqualTo("Observado");
        assertThat(d.getObservacion()).contains("no es legible");
        verify(notificaciones).save(any(Notificacion.class));
    }

    @Test
    @DisplayName("la oficina de otra área no puede revisar el trámite")
    void otraOficinaNoRevisa() {
        Tramite t = Datos.tramite(1, alumno, Datos.procedimiento(1, "10.00", escuela), "Registrado", "Pendiente");
        Documento d = t.getDocumentos().get(0);
        when(documentos.findById(d.getId())).thenReturn(Optional.of(d));
        when(tramites.findById(1)).thenReturn(Optional.of(t));

        assertThrows(NoEncontradoException.class, () -> servicio.validarDocumento(d.getId(), "20000003"));
    }

    @Test
    @DisplayName("al validar el último documento pendiente el trámite pasa a En revisión")
    void validarPasaARevision() {
        Tramite t = Datos.tramite(1, alumno, Datos.procedimiento(1, "10.00", escuela), "Registrado", "Pendiente");
        Documento d = t.getDocumentos().get(0);
        when(documentos.findById(d.getId())).thenReturn(Optional.of(d));
        when(tramites.findById(1)).thenReturn(Optional.of(t));
        when(tramites.save(t)).thenReturn(t);

        TramiteDTO dto = servicio.validarDocumento(d.getId(), "20000001");

        assertThat(d.getEstado()).isEqualTo("Validado");
        assertThat(dto.estado()).isEqualTo("En revisión");
    }

    // ===== RF-17: aprobar y finalizar =====

    @Test
    @DisplayName("aprobar con documentos sin validar lanza ConflictoException")
    void aprobarSinValidar() {
        Tramite t = Datos.tramite(1, alumno, Datos.procedimiento(1, "10.00", escuela), "En revisión", "Pendiente");
        when(tramites.findById(1)).thenReturn(Optional.of(t));

        ConflictoException e = assertThrows(ConflictoException.class, () -> servicio.cambiarEstado(1, "Aprobado", "20000001"));

        assertThat(e.getMessage()).contains("validados");
        assertThat(t.getEstado()).isEqualTo("En revisión");
    }

    @Test
    @DisplayName("finalizar un trámite que no está aprobado lanza ConflictoException")
    void finalizarSinAprobar() {
        Tramite t = Datos.tramite(1, alumno, Datos.procedimiento(1, "10.00", escuela), "En revisión", "Validado");
        when(tramites.findById(1)).thenReturn(Optional.of(t));

        assertThrows(ConflictoException.class, () -> servicio.cambiarEstado(1, "Finalizado", "20000001"));
    }

    @Test
    @DisplayName("con todos los documentos validados se aprueba y luego se finaliza")
    void aprobarYFinalizar() {
        Tramite t = Datos.tramite(1, alumno, Datos.procedimiento(1, "10.00", escuela), "En revisión", "Validado");
        when(tramites.findById(1)).thenReturn(Optional.of(t));
        when(tramites.save(t)).thenReturn(t);

        assertThat(servicio.cambiarEstado(1, "Aprobado", "20000001").estado()).isEqualTo("Aprobado");
        assertThat(servicio.cambiarEstado(1, "Finalizado", "20000001").estado()).isEqualTo("Finalizado");
    }

    // ===== RF-16: subsanar =====

    @Test
    @DisplayName("volver a subir un documento que no está observado lanza ConflictoException")
    void subsanarDocumentoNoObservado() {
        Tramite t = Datos.tramite(1, alumno, Datos.procedimiento(1, "10.00", escuela), "En revisión", "Pendiente");
        Documento d = t.getDocumentos().get(0);
        when(documentos.findById(d.getId())).thenReturn(Optional.of(d));

        assertThrows(ConflictoException.class, () -> servicio.subsanar(d.getId(), pdf("nuevo.pdf"), "215719"));
    }

    @Test
    @DisplayName("al corregir el único documento observado el trámite vuelve a En revisión")
    void subsanarVuelveARevision() {
        Tramite t = Datos.tramite(1, alumno, Datos.procedimiento(1, "10.00", escuela), "Observado", "Validado");
        Documento d = t.getDocumentos().get(1);
        d.setEstado("Observado");
        d.setObservacion("No se lee");
        when(documentos.findById(d.getId())).thenReturn(Optional.of(d));
        when(archivos.guardar(any())).thenReturn("nuevo-guardado.pdf");
        when(tramites.save(t)).thenReturn(t);

        TramiteDTO dto = servicio.subsanar(d.getId(), pdf("nuevo.pdf"), "215719");

        assertThat(d.getEstado()).isEqualTo("Pendiente");
        assertThat(d.getObservacion()).isNull();
        assertThat(dto.estado()).isEqualTo("En revisión");
        verify(archivos).borrar("ruta2");
    }

    @Test
    @DisplayName("subsanar no permite que el trámite pase de 50 MB en total (RF-04)")
    void subsanarSuperaElTotal() {
        Tramite t = Datos.tramite(1, alumno, Datos.procedimiento(1, "10.00", escuela), "Observado", "Validado");
        t.getDocumentos().get(0).setTamanoBytes(ArchivoServicio.MAX_BYTES - 100);
        Documento d = t.getDocumentos().get(1);
        d.setEstado("Observado");
        when(documentos.findById(d.getId())).thenReturn(Optional.of(d));

        ValidacionException e = assertThrows(ValidacionException.class,
                () -> servicio.subsanar(d.getId(), pdf("nuevo.pdf"), "215719"));

        assertThat(e.getMessage()).contains("50 MB en total");
        verify(archivos, never()).guardar(any());
    }

    @Test
    @DisplayName("registrar con una dirección demasiado larga lanza ValidacionException")
    void registrarDireccionLarga() {
        when(procedimientos.findById(1)).thenReturn(Optional.of(Datos.procedimiento(1, "0.00", escuela)));
        NuevoTramite n = new NuevoTramite(1, "Solicitud", null, "Información para mi proyecto", null, null,
                "x".repeat(201), null, null, null, List.of(1, 2, 3), List.of(pdf("a.pdf"), pdf("b.pdf"), pdf("c.pdf")));

        ValidacionException e = assertThrows(ValidacionException.class, () -> servicio.registrar("215719", n));

        assertThat(e.getErrores()).containsExactly("La dirección no puede pasar de 200 caracteres");
        verify(tramites, never()).save(any());
    }
}
