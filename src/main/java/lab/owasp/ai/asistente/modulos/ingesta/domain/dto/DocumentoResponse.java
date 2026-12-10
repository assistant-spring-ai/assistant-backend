package lab.owasp.ai.asistente.modulos.ingesta.domain.dto;

/**
 * Documento cargado, agrupado desde {@code vector_store}. {@code expediente} solo existe en las solicitudes;
 * {@code cargadoPor} y {@code fechaCarga} pueden faltar en documentos cargados antes de este registro.
 */
public record DocumentoResponse(String documento, String tipo, String expediente, int fragmentos,
        String cargadoPor, String fechaCarga) {
}
