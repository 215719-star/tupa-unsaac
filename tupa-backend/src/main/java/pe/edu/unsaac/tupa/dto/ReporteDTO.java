package pe.edu.unsaac.tupa.dto;

import java.util.List;
import java.util.Map;

public record ReporteDTO(long total, Map<String, Long> porEstado, List<ConteoDTO> porProcedimiento, List<ConteoDTO> porOficina, List<ConteoDTO> porMes) { }
