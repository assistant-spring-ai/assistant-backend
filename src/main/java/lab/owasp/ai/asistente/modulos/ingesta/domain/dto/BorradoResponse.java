package lab.owasp.ai.asistente.modulos.ingesta.domain.dto;

/** Cantidad de fragmentos borrados; {@code documento} es nulo al vaciar toda la base vectorial. */
public record BorradoResponse(String documento, int borrados) {
}
