package lab.owasp.ai.asistente.modulos.consulta.domain.dto;

import java.util.List;

public record ConsultaResponse(String respuesta, boolean bloqueado, List<String> fragmentos) {
}
