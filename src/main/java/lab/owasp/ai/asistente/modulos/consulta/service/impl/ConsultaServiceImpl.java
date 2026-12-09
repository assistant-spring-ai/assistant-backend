package lab.owasp.ai.asistente.modulos.consulta.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;

import lab.owasp.ai.asistente.modulos.consulta.domain.dto.ConsultaRequest;
import lab.owasp.ai.asistente.modulos.consulta.domain.dto.ConsultaResponse;
import lab.owasp.ai.asistente.modulos.consulta.service.ConsultaService;

@Service
public class ConsultaServiceImpl implements ConsultaService {

    @Override
    public ConsultaResponse consultar(ConsultaRequest request) {
        // TODO: flujo RAG (recuperación en pgvector + generación en Ollama).
        return new ConsultaResponse("Asistente aún no implementado.", false, List.of());
    }
}
