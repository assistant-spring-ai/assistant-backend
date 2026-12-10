package lab.owasp.ai.asistente.modulos.ingesta.service;

import java.util.List;
import java.util.Map;

import org.springframework.web.multipart.MultipartFile;

import lab.owasp.ai.asistente.modulos.ingesta.domain.dto.ArchivoIngestadoResponse;

public interface IngestaService {

    /**
     * Carga archivos .txt/.pdf: lee el texto, lo fragmenta y lo indexa en {@code vector_store}.
     * Un documento que ya existe se reemplaza. Sin filtro de contenido: se guarda tal como llega.
     */
    List<ArchivoIngestadoResponse> cargar(String tipo, List<MultipartFile> archivos, String usuario);

    /** Corpus base: vacía el índice y lo llena con expedientes, documentos de patente y los PDF de la carpeta de docs. */
    Map<String, Integer> ingestarBase();
}
