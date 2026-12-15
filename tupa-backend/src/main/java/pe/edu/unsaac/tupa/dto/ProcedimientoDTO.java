package pe.edu.unsaac.tupa.dto;

import java.math.BigDecimal;
import java.util.List;

public record ProcedimientoDTO(Integer id, Integer categoriaId, String categoria, Integer oficinaId, String oficina, String nombre, BigDecimal costo, int plazoDias, boolean activo, List<RequisitoDTO> requisitos) { }
