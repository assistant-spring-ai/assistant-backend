package lab.owasp.ai.asistente.comun.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lab.owasp.ai.asistente.comun.dao.RegistroUsoDao;
import lab.owasp.ai.asistente.comun.service.MonitorUsoService;
import lab.owasp.ai.asistente.config.ControlesProperties;
import lab.owasp.ai.asistente.config.MonitoreoProperties;

/**
 * Control detectivo: no bloquea ni modifica la respuesta. Una falla del registro se anota en el log
 * y nunca interrumpe la consulta.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MonitorUsoServiceImpl implements MonitorUsoService {

    private final RegistroUsoDao registroUsoDao;
    private final ControlesProperties controles;
    private final MonitoreoProperties monitoreo;

    @Override
    public void registrarConsulta(String usuario, String pregunta, List<String> fragmentos, String filtroEntrada,
            String patron, String filtroSalida, String respuesta, boolean bloqueado) {
        if (!controles.monitorUse()) {
            return;
        }
        try {
            registroUsoDao.registrarConsulta(usuario, pregunta, fragmentos, filtroEntrada, patron, filtroSalida,
                    respuesta, bloqueado);
            if (bloqueado) {
                evaluarAlerta(usuario);
            }
        } catch (RuntimeException e) {
            log.error("MONITOR USE: no se pudo registrar la consulta del usuario {}", usuario, e);
        }
    }

    /** Alerta una sola vez por ventana cuando el usuario alcanza el umbral de bloqueos. */
    private void evaluarAlerta(String usuario) {
        int ventana = monitoreo.ventanaMinutos();
        int bloqueos = registroUsoDao.contarBloqueosRecientes(usuario, ventana);
        if (bloqueos >= monitoreo.umbralBloqueos() && !registroUsoDao.existeAlertaReciente(usuario, ventana)) {
            registroUsoDao.registrarAlerta(usuario, bloqueos, monitoreo.umbralBloqueos(), ventana);
            log.warn("MONITOR USE ALERTA: el usuario {} acumula {} respuestas bloqueadas en {} minutos (umbral {})",
                    usuario, bloqueos, ventana, monitoreo.umbralBloqueos());
        }
    }
}
