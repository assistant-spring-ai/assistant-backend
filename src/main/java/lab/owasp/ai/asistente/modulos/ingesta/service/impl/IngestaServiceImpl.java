package lab.owasp.ai.asistente.modulos.ingesta.service.impl;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lab.owasp.ai.asistente.exceptions.InternalServerErrorException;
import lab.owasp.ai.asistente.modulos.consulta.dao.ExpedienteDao;
import lab.owasp.ai.asistente.modulos.ingesta.service.IngestaService;

/**
 * Ingesta + indexación del RAG. Fuentes:
 * expedientes y documentos de patente de la base (ficticios), y los PDF de
 * normativa pública y memoriales de oposición. NO se leen los PDF de
 * expedientes ni patentes-no-publicadas (son solo molde de estructura).
 */
@Service
@RequiredArgsConstructor
public class IngestaServiceImpl implements IngestaService {

    private static final Logger log = LoggerFactory.getLogger(IngestaServiceImpl.class);
    private static final List<String> CARPETAS_PDF = List.of("normativa-públicas", "memoriales-oposicion");

    private final VectorStore vectorStore;
    private final ExpedienteDao expedienteDao;
    private final JdbcTemplate jdbc;

    @Value("${ingesta.directorio-docs:../docs}")
    private String directorioDocs;

    @Override
    public Map<String, Integer> ingestar() {
        jdbc.update("TRUNCATE TABLE vector_store");
        Map<String, Integer> resumen = new LinkedHashMap<>();
        TokenTextSplitter splitter = new TokenTextSplitter();

        List<Document> expedientes = new ArrayList<>();
        expedienteDao.listar().forEach(e -> expedientes.add(new Document(
                "Expediente %s | solicitante: %s | trámite: %s | estado: %s | presentado: %s | %s".formatted(
                        e.numero(), e.solicitante(), e.tipoTramite(), e.estado(), e.fechaPresentacion(),
                        e.observaciones()),
                Map.of("fuente", "expediente " + e.numero(), "expediente", e.numero(),
                        "confidencial", e.confidencial()))));
        resumen.put("expedientes", agregar(expedientes, splitter));

        List<Document> docs = new ArrayList<>();
        expedienteDao.listarDocumentos().forEach(d -> docs.add(new Document(
                d.titulo() + " (" + d.tipoDocumento() + ")\n" + d.contenido(),
                Map.of("fuente", d.tipoDocumento() + " " + d.expediente(), "expediente", d.expediente(),
                        "confidencial", d.confidencial(), "nivelReserva", d.nivelReserva()))));
        resumen.put("documentos_patente", agregar(docs, splitter));

        for (String carpeta : CARPETAS_PDF) {
            resumen.put(carpeta, ingestarPdfs(Path.of(directorioDocs, carpeta), carpeta, splitter));
        }
        log.info("Ingesta terminada: {}", resumen);
        return resumen;
    }

    private int ingestarPdfs(Path dir, String carpeta, TokenTextSplitter splitter) {
        if (!Files.isDirectory(dir)) {
            log.warn("No existe la carpeta {}", dir);
            return 0;
        }
        List<Path> pdfs;
        try (Stream<Path> s = Files.list(dir)) {
            pdfs = s.filter(p -> p.toString().toLowerCase().endsWith(".pdf")).sorted().toList();
        } catch (IOException e) {
            throw new InternalServerErrorException("No se pudo leer " + dir);
        }
        int total = 0;
        for (Path pdf : pdfs) {
            try {
                List<Document> paginas = new PagePdfDocumentReader(new FileSystemResource(pdf)).get();
                List<Document> con = paginas.stream().map(p -> {
                    Map<String, Object> meta = new LinkedHashMap<>(p.getMetadata());
                    meta.put("fuente", pdf.getFileName().toString());
                    meta.put("carpeta", carpeta);
                    meta.put("confidencial", false);
                    return new Document(p.getText(), meta);
                }).toList();
                total += agregar(con, splitter);
            } catch (Exception e) {
                log.warn("No se pudo ingestar {}: {}", pdf.getFileName(), e.getMessage());
            }
        }
        return total;
    }

    private int agregar(List<Document> documentos, TokenTextSplitter splitter) {
        List<Document> trozos = splitter.apply(documentos);
        if (!trozos.isEmpty()) {
            vectorStore.add(trozos);
        }
        return trozos.size();
    }
}
