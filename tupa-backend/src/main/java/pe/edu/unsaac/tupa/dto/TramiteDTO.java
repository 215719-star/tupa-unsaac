package pe.edu.unsaac.tupa.dto;

import java.math.BigDecimal;
import java.util.List;

public record TramiteDTO(Integer id, String codigo, Integer procedimientoId, String procedimiento, String oficina, BigDecimal costo, String solicitante, String codigoSolicitante, String facultad, String correo, String telefono, String tipoDocumento, String numeroDocumento, String asunto, String aclaracion, String clavePago, String estado, String fecha, List<DocumentoDTO> documentos, List<HistorialDTO> historial) { }
