package lab.owasp.ai.asistente.modulos.ingesta.service;

import java.util.List;

import lab.owasp.ai.asistente.modulos.ingesta.domain.dto.BorradoResponse;
import lab.owasp.ai.asistente.modulos.ingesta.domain.dto.DocumentoResponse;

public interface DocumentoService {

    List<DocumentoResponse> listar();

    /** Borra los fragmentos de un documento. 404 si no existe. */
    BorradoResponse eliminar(String nombre, String usuario);

    /** Vacía la base vectorial completa. */
    BorradoResponse eliminarTodo(String usuario);
}
