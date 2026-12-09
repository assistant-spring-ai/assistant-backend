package lab.owasp.ai.asistente.modulos.consulta.service;

import lab.owasp.ai.asistente.modulos.consulta.domain.dto.ConsultaRequest;
import lab.owasp.ai.asistente.modulos.consulta.domain.dto.ConsultaResponse;

public interface ConsultaService {
    ConsultaResponse consultar(ConsultaRequest request);
}
