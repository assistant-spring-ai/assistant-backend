package lab.owasp.ai.asistente.modulos.ingesta.dao;

import java.util.List;

import lab.owasp.ai.asistente.modulos.ingesta.domain.dto.DocumentoResponse;

/** Acceso SQL a los documentos cargados en {@code vector_store} (agrupados por {@code metadata->>'documento'}). */
public interface DocumentoDao {

    List<DocumentoResponse> listar();

    /** Borra los fragmentos del documento y devuelve cuántos eran. */
    int eliminar(String documento);

    /** Vacía {@code vector_store} y devuelve cuántos fragmentos había. */
    int eliminarTodo();
}
