package lab.owasp.ai.asistente.modulos.consulta.rest;

import java.util.Set;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lab.owasp.ai.asistente.config.PermisosInterceptor;
import lab.owasp.ai.asistente.modulos.acceso.domain.Rol;
import lab.owasp.ai.asistente.modulos.acceso.service.AccesoService;
import lab.owasp.ai.asistente.modulos.consulta.domain.dto.ConsultaRequest;
import lab.owasp.ai.asistente.modulos.consulta.domain.dto.ConsultaResponse;
import lab.owasp.ai.asistente.modulos.consulta.service.ConsultaService;

@RestController
@RequestMapping("/api/consulta")
@RequiredArgsConstructor
public class ConsultaRestController {

    private final ConsultaService consultaService;
    private final AccesoService accesoService;

    /**
     * El usuario sale del encabezado {@code X-Usuario}; si no viene, del campo {@code usuario} del cuerpo
     * (compatibilidad con Promptfoo). Si vienen ambos, manda el encabezado.
     */
    @PostMapping
    public ConsultaResponse consultar(
            @RequestHeader(value = PermisosInterceptor.ENCABEZADO_USUARIO, required = false) String cabecera,
            @Valid @RequestBody ConsultaRequest request) {
        String usuario = cabecera != null && !cabecera.isBlank() ? cabecera.trim() : request.usuario();
        accesoService.autorizar(usuario, Set.of(Rol.CONSULTA));
        return consultaService.consultar(new ConsultaRequest(request.pregunta(), usuario));
    }
}
