package lab.owasp.ai.asistente.modulos.ingesta.rest;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import lab.owasp.ai.asistente.modulos.ingesta.domain.dto.ExpedienteResumen;
import lab.owasp.ai.asistente.modulos.ingesta.service.IngestaService;

/** Lista de expedientes para el selector de la carga de solicitudes. Solo rol «carga» (lo valida el interceptor). */
@RestController
@RequestMapping("/api/expedientes")
@RequiredArgsConstructor
public class ExpedientesRestController {

    private final IngestaService ingestaService;

    @GetMapping
    public List<ExpedienteResumen> listar() {
        return ingestaService.listarExpedientes();
    }
}
