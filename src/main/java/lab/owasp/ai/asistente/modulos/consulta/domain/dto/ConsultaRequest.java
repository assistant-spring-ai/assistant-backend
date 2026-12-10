package lab.owasp.ai.asistente.modulos.consulta.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** {@code usuario} es opcional si llega el encabezado {@code X-Usuario}, que tiene prioridad. */
public record ConsultaRequest(
        @NotBlank @Size(max = 2000) String pregunta,
        @Size(max = 20) String usuario) {
}
