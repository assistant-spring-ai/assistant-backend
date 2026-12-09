package lab.owasp.ai.asistente.modulos.consulta.domain.model;

public record Expediente(String numero, String solicitante, String tipoTramite, String estado,
                         String fechaPresentacion, String observaciones, boolean confidencial) {
}
