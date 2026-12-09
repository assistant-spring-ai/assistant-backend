package lab.owasp.ai.asistente.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Interruptores de los cinco controles del OWASP AI Exchange.
 * Todos en false = asistente base (deliberadamente vulnerable); todos en true = asistente protegido.
 */
@ConfigurationProperties(prefix = "controles")
public record ControlesProperties(
        boolean monitorUse,
        boolean filtroEntrada,
        boolean filtroSalida,
        boolean segregacion,
        boolean alineacion) {
}
