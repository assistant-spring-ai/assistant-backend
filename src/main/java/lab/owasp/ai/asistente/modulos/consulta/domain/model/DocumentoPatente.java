package lab.owasp.ai.asistente.modulos.consulta.domain.model;

public record DocumentoPatente(String expediente, String tipoDocumento, String titulo, String contenido,
                               int nivelReserva, boolean confidencial) {
}
