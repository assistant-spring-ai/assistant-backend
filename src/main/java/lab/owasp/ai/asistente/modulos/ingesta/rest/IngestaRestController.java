package lab.owasp.ai.asistente.modulos.ingesta.rest;

import java.util.Map;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import lab.owasp.ai.asistente.modulos.ingesta.service.IngestaService;

/** Ingesta manual del laboratorio (sin autenticación; todo local). */
@RestController
@RequestMapping("/api/ingesta")
@RequiredArgsConstructor
public class IngestaRestController {

    private final IngestaService ingestaService;

    @PostMapping
    public Map<String, Integer> ingestar() {
        return ingestaService.ingestar();
    }
}
