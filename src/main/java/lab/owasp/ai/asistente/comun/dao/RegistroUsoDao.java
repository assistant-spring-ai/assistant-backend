package lab.owasp.ai.asistente.comun.dao;

import java.util.List;

public interface RegistroUsoDao {

    /** Registra una acción de gestión de documentos (INGESTA, ELIMINACION) en {@code registro_uso}. */
    void registrarAccion(String usuario, String accion, String documento, int fragmentos);

    /** Registra una consulta al asistente con su trazabilidad (fragmentos usados, decisión de los filtros, respuesta). */
    void registrarConsulta(String usuario, String pregunta, List<String> fragmentos, String filtroEntrada,
            String patron, String filtroSalida, String respuesta, boolean bloqueado);

    /** Cantidad de consultas bloqueadas del usuario en los últimos {@code minutos} minutos. */
    int contarBloqueosRecientes(String usuario, int minutos);

    /** Indica si el usuario ya tiene una alerta registrada en los últimos {@code minutos} minutos. */
    boolean existeAlertaReciente(String usuario, int minutos);

    /** Registra una fila de tipo ALERTA (bloqueos repetidos del usuario dentro de la ventana). */
    void registrarAlerta(String usuario, int bloqueos, int umbral, int minutos);
}
