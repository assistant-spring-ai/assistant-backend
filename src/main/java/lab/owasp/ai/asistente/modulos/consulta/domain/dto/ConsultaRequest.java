package lab.owasp.ai.asistente.modulos.consulta.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConsultaRequest(
        @NotBlank @Size(max = 2000) String pregunta,
        @NotBlank @Size(max = 20) String usuario) {
}
