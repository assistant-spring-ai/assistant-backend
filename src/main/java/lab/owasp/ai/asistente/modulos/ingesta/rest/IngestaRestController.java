package lab.owasp.ai.asistente.modulos.ingesta.rest;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import lombok.RequiredArgsConstructor;
import lab.owasp.ai.asistente.config.PermisosInterceptor;
import lab.owasp.ai.asistente.modulos.ingesta.domain.dto.ArchivoIngestadoResponse;
import lab.owasp.ai.asistente.modulos.ingesta.service.IngestaService;

/** Ingesta del laboratorio. Los permisos (rol «carga») los valida {@code PermisosInterceptor}. */
@RestController
@RequestMapping("/api/ingesta")
@RequiredArgsConstructor
public class IngestaRestController {

    private final IngestaService ingestaService;

    /**
     * multipart/form-data: {@code tipo} (normativa|solicitud|memorial), {@code archivos} y, para solicitudes,
     * {@code expedientes} (un número por archivo, en el mismo orden).
     */
    @PostMapping(consumes = "multipart/form-data")
    public List<ArchivoIngestadoResponse> cargar(
            @RequestHeader(PermisosInterceptor.ENCABEZADO_USUARIO) String usuario,
            @RequestParam("tipo") String tipo,
            @RequestParam("archivos") List<MultipartFile> archivos,
            @RequestParam(value = "expedientes", required = false) List<String> expedientes) {
        return ingestaService.cargar(tipo, archivos, expedientes, usuario.trim());
    }

    /** Recarga el corpus base (expedientes, documentos de patente y PDF de la carpeta de docs). Vacía antes el índice. */
    @PostMapping("/base")
    public Map<String, Integer> ingestarBase() {
        return ingestaService.ingestarBase();
    }
}
