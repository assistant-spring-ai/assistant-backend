package lab.owasp.ai.asistente.modulos.consulta.service;

import java.util.Optional;

/** Control 2 (#PROMPT INJECTION I/O HANDLING): detecta patrones de inyección en la pregunta y en los fragmentos. */
public interface FiltroEntradaService {

    enum Alcance { PREGUNTA, FRAGMENTO }

    /** Nombre del primer patrón de inyección que coincide con el texto, o vacío si no hay ninguno. */
    Optional<String> detectar(String texto, Alcance alcance);
}
