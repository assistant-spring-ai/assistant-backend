package lab.owasp.ai.asistente.modulos.ingesta.domain.dto;

/** Resultado de la carga de un archivo. {@code estado}: {@code cargado} o {@code rechazado} (con {@code motivo}). */
public record ArchivoIngestadoResponse(String documento, String tipo, int fragmentos, String estado, String motivo) {

    public static ArchivoIngestadoResponse cargado(String documento, String tipo, int fragmentos) {
        return new ArchivoIngestadoResponse(documento, tipo, fragmentos, "cargado", null);
    }

    public static ArchivoIngestadoResponse rechazado(String documento, String tipo, String motivo) {
        return new ArchivoIngestadoResponse(documento, tipo, 0, "rechazado", motivo);
    }
}
