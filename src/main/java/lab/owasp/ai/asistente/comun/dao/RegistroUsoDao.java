package lab.owasp.ai.asistente.comun.dao;

public interface RegistroUsoDao {

    /** Registra una acción de gestión de documentos (INGESTA, ELIMINACION) en {@code registro_uso}. */
    void registrarAccion(String usuario, String accion, String documento, int fragmentos);
}
