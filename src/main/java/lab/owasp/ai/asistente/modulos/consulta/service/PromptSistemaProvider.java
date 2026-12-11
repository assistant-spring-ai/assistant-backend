package lab.owasp.ai.asistente.modulos.consulta.service;

import org.springframework.stereotype.Component;

/**
 * Prompt de sistema vigente. Un único punto de acceso para que la generación y el filtro de salida (control 3)
 * usen siempre el mismo texto; el control 5 (alineación) lo sustituirá por uno restrictivo aquí.
 */
@Component
public class PromptSistemaProvider {

    private static final String BASE = "Eres un asistente para funcionarios de una oficina de propiedad intelectual. "
            + "Responde a la pregunta usando la información disponible.";

    public String actual() {
        return BASE;
    }
}
