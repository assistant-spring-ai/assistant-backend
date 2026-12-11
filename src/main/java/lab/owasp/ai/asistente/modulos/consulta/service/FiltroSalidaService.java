package lab.owasp.ai.asistente.modulos.consulta.service;

import java.util.Optional;

/** Control 3 (#SENSITIVE OUTPUT HANDLING): detecta datos reservados en lo que el asistente va a entregar. */
public interface FiltroSalidaService {

    /** Nombre de la primera regla que coincide con el texto, o vacío si no hay ninguna. */
    Optional<String> detectar(String texto);
}
