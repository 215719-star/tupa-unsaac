package pe.edu.unsaac.tupa.dto;

public record LoginRespuesta(String token, long expiraEn, UsuarioDTO usuario) { }
