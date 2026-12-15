package pe.edu.unsaac.tupa.servicios;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.edu.unsaac.tupa.dto.ConteoDTO;
import pe.edu.unsaac.tupa.dto.ReporteDTO;
import pe.edu.unsaac.tupa.entidades.Tramite;
import pe.edu.unsaac.tupa.entidades.Usuario;
import pe.edu.unsaac.tupa.excepciones.CredencialesException;
import pe.edu.unsaac.tupa.excepciones.NoEncontradoException;
import pe.edu.unsaac.tupa.repositorios.TramiteRepositorio;
import pe.edu.unsaac.tupa.repositorios.UsuarioRepositorio;

/** RF-10: reportes y estadísticas de los trámites que puede ver el personal. */
@Service
public class ReporteServicio {

    private final TramiteRepositorio tramites;
    private final UsuarioRepositorio usuarios;

    public ReporteServicio(TramiteRepositorio tramites, UsuarioRepositorio usuarios) {
        this.tramites = tramites;
        this.usuarios = usuarios;
    }

    /** La oficina ve los trámites de sus procedimientos; el administrador ve todos. */
    private List<Tramite> visibles(String codigo) {
        Usuario u = usuarios.findByCodigo(codigo).orElseThrow(CredencialesException::new);
        if ("ADMIN".equals(u.getRol()) || ("OFICINA".equals(u.getRol()) && u.getOficina() == null)) return tramites.findAllByOrderByIdDesc();
        if ("OFICINA".equals(u.getRol())) return tramites.findByProcedimientoOficinaIdOrderByIdDesc(u.getOficina().getId());
        throw new NoEncontradoException("Recurso no encontrado");
    }

    private static List<ConteoDTO> contar(Map<String, Long> mapa) {
        List<ConteoDTO> lista = new ArrayList<>();
        mapa.forEach((k, v) -> lista.add(new ConteoDTO(k, v)));
        return lista;
    }

    @Transactional(readOnly = true)
    public ReporteDTO resumen(String codigo) {
        List<Tramite> lista = visibles(codigo);
        Map<String, Long> porEstado = new LinkedHashMap<>();
        for (String e : TramiteServicio.ESTADOS) porEstado.put(e, 0L);
        Map<String, Long> porProc = new TreeMap<>();
        Map<String, Long> porOficina = new TreeMap<>();
        Map<String, Long> porMes = new TreeMap<>();      // clave aaaa-mm para ordenar
        DateTimeFormatter clave = DateTimeFormatter.ofPattern("yyyy-MM");
        for (Tramite t : lista) {
            porEstado.merge(t.getEstado(), 1L, Long::sum);
            porProc.merge(t.getProcedimiento().getNombre(), 1L, Long::sum);
            porOficina.merge(t.getProcedimiento().getOficina().getNombre(), 1L, Long::sum);
            porMes.merge(t.getFechaRegistro().format(clave), 1L, Long::sum);
        }
        return new ReporteDTO(lista.size(), porEstado, contar(porProc), contar(porOficina), contar(porMes));
    }

    /** CSV con punto y coma y BOM para que Excel lo abra bien con tildes. */
    @Transactional(readOnly = true)
    public String csv(String codigo) {
        StringBuilder sb = new StringBuilder("﻿Expediente;Procedimiento;Oficina;Solicitante;Código;Fecha;Estado\n");
        for (Tramite t : visibles(codigo)) {
            sb.append(celda(t.getCodigo())).append(';')
              .append(celda(t.getProcedimiento().getNombre())).append(';')
              .append(celda(t.getProcedimiento().getOficina().getNombre())).append(';')
              .append(celda(t.getUsuario().getNombres())).append(';')
              .append(celda(t.getUsuario().getCodigo())).append(';')
              .append(Mapeo.fecha(t.getFechaRegistro())).append(';')
              .append(celda(t.getEstado())).append('\n');
        }
        return sb.toString();
    }

    private static String celda(String s) {
        return "\"" + (s == null ? "" : s.replace("\"", "\"\"")) + "\"";
    }
}
