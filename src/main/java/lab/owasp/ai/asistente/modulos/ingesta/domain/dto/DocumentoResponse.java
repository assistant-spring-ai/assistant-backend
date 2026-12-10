package lab.owasp.ai.asistente.modulos.ingesta.domain.dto;

/** Documento cargado, agrupado desde {@code vector_store}. Los campos de origen pueden ser nulos en la carga base. */
public record DocumentoResponse(String documento, String tipo, int fragmentos, String cargadoPor, String fechaCarga) {
}
