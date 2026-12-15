package pe.edu.unsaac.tupa.dto;

public record UsuarioDTO(Integer id, String codigo, String tipoDocumento, String nombres, String correo, String telefono, String direccion, Integer facultadId, String facultad, Integer carreraId, String carrera, String rol, Integer oficinaId, String oficina, boolean activo) { }
