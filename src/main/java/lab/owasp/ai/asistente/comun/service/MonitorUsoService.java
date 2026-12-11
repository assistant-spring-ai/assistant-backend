package lab.owasp.ai.asistente.comun.service;

import java.util.List;

/** Control #MONITOR USE: registra cada consulta en {@code registro_uso} y alerta ante bloqueos repetidos. */
public interface MonitorUsoService {

    void registrarConsulta(String usuario, String pregunta, List<String> fragmentos, String filtroEntrada,
            String patron, String filtroSalida, String respuesta, boolean bloqueado);
}
