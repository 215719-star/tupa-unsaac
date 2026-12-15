package pe.edu.unsaac.tupa.dto;

public record DocumentoDTO(Integer id, Integer requisitoId, String nombre, String archivo, long tamanoBytes, String estado, String observacion, String subidoEn) { }
