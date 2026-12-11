package lab.owasp.ai.asistente.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Parámetros de la alerta del control #MONITOR USE: se alerta cuando un mismo usuario acumula
 * {@code umbralBloqueos} respuestas bloqueadas dentro de {@code ventanaMinutos}.
 * Cada cambio de estos valores se anota en la bitácora (fecha, motivo y efecto).
 */
@ConfigurationProperties(prefix = "monitoreo")
public record MonitoreoProperties(
        @DefaultValue("3") int umbralBloqueos,
        @DefaultValue("10") int ventanaMinutos) {
}
