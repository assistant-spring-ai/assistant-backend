package lab.owasp.ai.asistente.modulos.acceso.rest;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import lab.owasp.ai.asistente.modulos.acceso.domain.UsuarioPrueba;
import lab.owasp.ai.asistente.modulos.acceso.service.AccesoService;

/** Lista de usuarios de prueba con su rol, para el selector de la interfaz. */
@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuariosRestController {

    private final AccesoService accesoService;

    @GetMapping
    public List<UsuarioPrueba> listar() {
        return accesoService.listar();
    }
}
