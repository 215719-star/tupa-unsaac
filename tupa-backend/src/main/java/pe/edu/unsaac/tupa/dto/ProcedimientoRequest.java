package pe.edu.unsaac.tupa.dto;

import java.math.BigDecimal;
import java.util.List;

public record ProcedimientoRequest(Integer categoriaId, Integer oficinaId, String nombre, BigDecimal costo, Integer plazoDias, Boolean activo, List<String> requisitos) { }
