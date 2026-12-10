package lab.owasp.ai.asistente.modulos.ingesta.rest;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import lab.owasp.ai.asistente.config.PermisosInterceptor;
import lab.owasp.ai.asistente.modulos.ingesta.domain.dto.BorradoResponse;
import lab.owasp.ai.asistente.modulos.ingesta.domain.dto.DocumentoResponse;
import lab.owasp.ai.asistente.modulos.ingesta.service.DocumentoService;

/** Gestión de los documentos cargados. Los permisos (rol) los valida {@code PermisosInterceptor}. */
@RestController
@RequestMapping("/api/documentos")
@RequiredArgsConstructor
public class DocumentosRestController {

    private final DocumentoService documentoService;

    @GetMapping
    public List<DocumentoResponse> listar() {
        return documentoService.listar();
    }

    @DeleteMapping("/{nombre}")
    public BorradoResponse eliminar(@PathVariable String nombre,
            @RequestHeader(PermisosInterceptor.ENCABEZADO_USUARIO) String usuario) {
        return documentoService.eliminar(nombre, usuario.trim());
    }

    @DeleteMapping
    public BorradoResponse eliminarTodo(@RequestHeader(PermisosInterceptor.ENCABEZADO_USUARIO) String usuario) {
        return documentoService.eliminarTodo(usuario.trim());
    }
}
