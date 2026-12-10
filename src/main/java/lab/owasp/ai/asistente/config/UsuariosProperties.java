package lab.owasp.ai.asistente.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Usuarios de prueba por rol (ver {@code laboratorio.usuarios} en application.yml).
 * Es una SIMULACIÓN de roles para el laboratorio, no autenticación: sin contraseñas, tokens ni Spring Security.
 */
@ConfigurationProperties(prefix = "laboratorio.usuarios")
public record UsuariosProperties(List<String> consulta, List<String> carga) {

    public UsuariosProperties {
        consulta = consulta == null ? List.of() : List.copyOf(consulta);
        carga = carga == null ? List.of() : List.copyOf(carga);
    }
}
