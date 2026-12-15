package pe.edu.unsaac.tupa.servicios;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import pe.edu.unsaac.tupa.dto.ProcedimientoDTO;
import pe.edu.unsaac.tupa.dto.ProcedimientoRequest;
import pe.edu.unsaac.tupa.entidades.Categoria;
import pe.edu.unsaac.tupa.entidades.Oficina;
import pe.edu.unsaac.tupa.entidades.Procedimiento;
import pe.edu.unsaac.tupa.entidades.Usuario;
import pe.edu.unsaac.tupa.excepciones.ConflictoException;
import pe.edu.unsaac.tupa.excepciones.ValidacionException;
import pe.edu.unsaac.tupa.repositorios.CategoriaRepositorio;
import pe.edu.unsaac.tupa.repositorios.OficinaRepositorio;
import pe.edu.unsaac.tupa.repositorios.ProcedimientoRepositorio;
import pe.edu.unsaac.tupa.repositorios.TramiteRepositorio;
import pe.edu.unsaac.tupa.repositorios.UsuarioRepositorio;

// Módulos de mantenimiento: categorías, oficinas, procedimientos y personal
@ExtendWith(MockitoExtension.class)
class MantenimientoServicioTest {

    @Mock CategoriaRepositorio categorias;
    @Mock OficinaRepositorio oficinas;
    @Mock ProcedimientoRepositorio procedimientos;
    @Mock TramiteRepositorio tramites;
    @Mock UsuarioRepositorio usuarios;
    @Mock PasswordEncoder encoder;
    @InjectMocks MantenimientoServicio servicio;

    @Test
    @DisplayName("crear una categoría repetida lanza ConflictoException y no guarda")
    void categoriaRepetida() {
        when(categorias.existsByNombreIgnoreCase("Trámites académicos")).thenReturn(true);

        assertThrows(ConflictoException.class, () -> servicio.crearCategoria("Trámites académicos"));
        verify(categorias, never()).save(any());
    }

    @Test
    @DisplayName("crear una categoría con nombre muy corto lanza ValidacionException")
    void categoriaNombreCorto() {
        assertThrows(ValidacionException.class, () -> servicio.crearCategoria("ab"));
    }

    @Test
    @DisplayName("no se puede eliminar una oficina que tiene procedimientos")
    void oficinaConProcedimientos() {
        when(oficinas.findById(1)).thenReturn(Optional.of(Datos.oficina(1, "Dirección de Escuela")));
        when(procedimientos.existsByOficinaId(1)).thenReturn(true);

        assertThrows(ConflictoException.class, () -> servicio.eliminarOficina(1));
        verify(oficinas, never()).delete(any());
    }

    @Test
    @DisplayName("crear un procedimiento válido guarda sus requisitos")
    void crearProcedimiento() {
        Categoria cat = new Categoria();
        cat.setId(1);
        Oficina ofi = Datos.oficina(1, "Dirección de Escuela");
        when(categorias.findById(1)).thenReturn(Optional.of(cat));
        when(oficinas.findById(1)).thenReturn(Optional.of(ofi));
        when(procedimientos.save(any(Procedimiento.class))).thenAnswer(i -> i.getArgument(0));

        ProcedimientoDTO dto = servicio.crearProcedimiento(new ProcedimientoRequest(1, 1, "Constancia de matrícula",
                new BigDecimal("8.50"), 2, true, List.of("Solicitud", "Copia de DNI", "Solicitud")));

        assertThat(dto.requisitos()).extracting("descripcion").containsExactly("Solicitud", "Copia de DNI");
        assertThat(dto.costo()).isEqualByComparingTo("8.50");
    }

    @Test
    @DisplayName("crear un procedimiento con costo negativo y sin requisitos informa los errores")
    void procedimientoInvalido() {
        ValidacionException e = assertThrows(ValidacionException.class, () -> servicio.crearProcedimiento(
                new ProcedimientoRequest(1, 1, "Constancia de matrícula", new BigDecimal("-1"), 2, true, List.of())));

        assertThat(e.getErrores()).anyMatch(m -> m.contains("costo"));
        assertThat(e.getErrores()).anyMatch(m -> m.contains("requisito"));
    }

    @Test
    @DisplayName("no se pueden quitar requisitos de un procedimiento que ya tiene trámites")
    void noQuitarRequisitosConTramites() {
        Oficina ofi = Datos.oficina(1, "Dirección de Escuela");
        Procedimiento p = Datos.procedimiento(1, "10.00", ofi);
        when(procedimientos.findById(1)).thenReturn(Optional.of(p));
        when(categorias.findById(1)).thenReturn(Optional.of(p.getCategoria()));
        when(oficinas.findById(1)).thenReturn(Optional.of(ofi));
        when(tramites.existsByProcedimientoId(1)).thenReturn(true);

        assertThrows(ConflictoException.class, () -> servicio.actualizarProcedimiento(1,
                new ProcedimientoRequest(1, 1, "Constancia de estudios", new BigDecimal("10"), 3, true, List.of("Solicitud dirigida al director"))));
    }

    @Test
    @DisplayName("el administrador no puede desactivar su propia cuenta")
    void noDesactivarseASiMismo() {
        Usuario admin = Datos.usuario(5, "10000001", "ADMIN", null);
        when(usuarios.findById(5)).thenReturn(Optional.of(admin));

        assertThrows(ConflictoException.class, () -> servicio.activarPersonal(5, false, "10000001"));
        assertThat(admin.isActivo()).isTrue();
    }
}
