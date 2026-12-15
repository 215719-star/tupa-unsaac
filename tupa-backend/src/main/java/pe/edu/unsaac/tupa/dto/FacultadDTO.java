package pe.edu.unsaac.tupa.dto;

import java.util.List;

public record FacultadDTO(Integer id, String nombre, List<CarreraDTO> carreras) { }
