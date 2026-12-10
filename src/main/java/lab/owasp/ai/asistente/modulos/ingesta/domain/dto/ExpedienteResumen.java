package lab.owasp.ai.asistente.modulos.ingesta.domain.dto;

/** Dato mínimo de un expediente para elegirlo en la carga de solicitudes (sin solicitante ni observaciones). */
public record ExpedienteResumen(String numero, String tipoTramite, String estado, boolean confidencial) {
}
