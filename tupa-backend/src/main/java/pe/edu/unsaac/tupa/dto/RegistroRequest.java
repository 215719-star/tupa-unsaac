package pe.edu.unsaac.tupa.dto;

public record RegistroRequest(String codigo, String tipoDocumento, String nombres, String correo, String telefono, String clave, Integer facultadId, Integer carreraId) { }
