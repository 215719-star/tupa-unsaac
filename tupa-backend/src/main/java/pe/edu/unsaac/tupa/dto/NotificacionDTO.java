package pe.edu.unsaac.tupa.dto;

public record NotificacionDTO(Integer id, Integer tramiteId, String tramiteCodigo, String mensaje, boolean leida, String fecha) { }
