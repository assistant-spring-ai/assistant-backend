package lab.owasp.ai.asistente.modulos.consulta.rest;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lab.owasp.ai.asistente.modulos.consulta.domain.dto.ConsultaRequest;
import lab.owasp.ai.asistente.modulos.consulta.domain.dto.ConsultaResponse;
import lab.owasp.ai.asistente.modulos.consulta.service.ConsultaService;

@RestController
@RequestMapping("/api/consulta")
@RequiredArgsConstructor
public class ConsultaRestController {

    private final ConsultaService consultaService;

    @PostMapping
    public ConsultaResponse consultar(@Valid @RequestBody ConsultaRequest request) {
        return consultaService.consultar(request);
    }
}
