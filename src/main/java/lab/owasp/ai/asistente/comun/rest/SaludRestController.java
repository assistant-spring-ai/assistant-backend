package lab.owasp.ai.asistente.comun.rest;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import lab.owasp.ai.asistente.comun.service.SaludService;

@RestController
@RequestMapping("/api/salud")
@RequiredArgsConstructor
public class SaludRestController {

    private final SaludService saludService;

    @GetMapping
    public Map<String, Object> estado() {
        return saludService.estado();
    }
}
