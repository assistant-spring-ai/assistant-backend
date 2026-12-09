package lab.owasp.ai.asistente.modulos.controles.rest;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import lab.owasp.ai.asistente.config.ControlesProperties;

/** Estado de los cinco controles. Solo lectura: se cambian por configuración, no por la API. */
@RestController
@RequestMapping("/api/controles")
@RequiredArgsConstructor
public class ControlesRestController {

    private final ControlesProperties controles;

    @GetMapping
    public ControlesProperties estado() {
        return controles;
    }
}
