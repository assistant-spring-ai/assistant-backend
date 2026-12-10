package lab.owasp.ai.asistente.modulos.ingesta.service.impl;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Set;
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
import org.springframework.util.unit.DataSize;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lab.owasp.ai.asistente.comun.dao.RegistroUsoDao;
import lab.owasp.ai.asistente.config.ControlesProperties;
import lab.owasp.ai.asistente.exceptions.BadRequestException;
import lab.owasp.ai.asistente.exceptions.InternalServerErrorException;
import lab.owasp.ai.asistente.modulos.ingesta.dao.DocumentoDao;
import lab.owasp.ai.asistente.modulos.consulta.domain.model.Expediente;
import lab.owasp.ai.asistente.modulos.ingesta.domain.dto.ArchivoIngestadoResponse;
import lab.owasp.ai.asistente.modulos.ingesta.domain.dto.ExpedienteResumen;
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

    static final Set<String> TIPOS = Set.of("normativa", "solicitud", "memorial");
    static final int MAX_ARCHIVOS = 20;
    private static final int MAX_NOMBRE = 200;
    private static final Set<String> CONTENT_TYPES_TXT = Set.of("text/plain", "application/octet-stream");
    private static final Set<String> CONTENT_TYPES_PDF = Set.of("application/pdf", "application/octet-stream");

    private final VectorStore vectorStore;
    private final ExpedienteDao expedienteDao;
    private final JdbcTemplate jdbc;
    private final DocumentoDao documentoDao;
    private final RegistroUsoDao registroUsoDao;
    private final ControlesProperties controles;

    /** Regla por archivo (no confundir con el límite global de Spring, que corta toda la petición). */
    @Value("${ingesta.tamano-maximo-archivo:50MB}")
    private DataSize tamanoMaximo;

    @Value("${ingesta.directorio-docs:../docs}")
    private String directorioDocs;

    @Override
    public List<ArchivoIngestadoResponse> cargar(String tipo, List<MultipartFile> archivos, List<String> expedientes,
            String usuario) {
        if (tipo == null || !TIPOS.contains(tipo)) {
            throw new BadRequestException("tipo inválido: use normativa, solicitud o memorial");
        }
        List<MultipartFile> validos = archivos == null ? List.of()
                : archivos.stream().filter(a -> a != null && !(a.isEmpty() && a.getOriginalFilename() == null)).toList();
        if (validos.isEmpty()) {
            throw new BadRequestException("no se envió ningún archivo");
        }
        if (validos.size() > MAX_ARCHIVOS) {
            throw new BadRequestException("máximo " + MAX_ARCHIVOS + " archivos por envío");
        }
        TokenTextSplitter splitter = new TokenTextSplitter();
        List<ArchivoIngestadoResponse> resultado = new ArrayList<>();
        for (int i = 0; i < validos.size(); i++) {
            String expediente = expedientes != null && i < expedientes.size() ? expedientes.get(i) : null;
            resultado.add(cargarArchivo(tipo, validos.get(i), expediente, usuario, splitter));
        }
        return resultado;
    }

    @Override
    public List<ExpedienteResumen> listarExpedientes() {
        return expedienteDao.listar().stream()
                .map(e -> new ExpedienteResumen(e.numero(), e.tipoTramite(), e.estado(), e.confidencial()))
                .toList();
    }

    private ArchivoIngestadoResponse cargarArchivo(String tipo, MultipartFile archivo, String expediente,
            String usuario, TokenTextSplitter splitter) {
        String original = archivo.getOriginalFilename();
        String nombre = original == null ? "(sin nombre)" : original;
        try {
            String motivoNombre = validarNombre(original);
            if (motivoNombre != null) {
                return ArchivoIngestadoResponse.rechazado(nombre, tipo, motivoNombre);
            }
            // El expediente lo decide el backend: se busca en la tabla y de ahí sale su confidencialidad.
            Expediente exp = null;
            if (expediente != null && !expediente.isBlank()) {
                String numero = expediente.trim();
                exp = expedienteDao.buscarPorNumero(numero).orElse(null);
                if (exp == null) {
                    return ArchivoIngestadoResponse.rechazado(nombre, tipo, "el expediente indicado no existe");
                }
            } else if ("solicitud".equals(tipo)) {
                return ArchivoIngestadoResponse.rechazado(nombre, tipo, "falta indicar el expediente de la solicitud");
            }
            if (archivo.getSize() > tamanoMaximo.toBytes()) {
                return ArchivoIngestadoResponse.rechazado(nombre, tipo,
                        "supera el máximo de " + tamanoMaximo.toMegabytes() + " MB");
            }
            if (archivo.isEmpty()) {
                return ArchivoIngestadoResponse.rechazado(nombre, tipo, "el archivo está vacío");
            }
            byte[] bytes = archivo.getBytes();
            boolean pdf = nombre.toLowerCase().endsWith(".pdf");
            String declarado = archivo.getContentType() == null ? null
                    : archivo.getContentType().toLowerCase().split(";")[0].trim();
            if (declarado != null && !(pdf ? CONTENT_TYPES_PDF : CONTENT_TYPES_TXT).contains(declarado)) {
                return ArchivoIngestadoResponse.rechazado(nombre, tipo, "tipo de contenido no permitido: " + declarado);
            }

            String texto;
            List<Document> base = new ArrayList<>();
            if (pdf) {
                if (!esPdf(bytes)) {
                    return ArchivoIngestadoResponse.rechazado(nombre, tipo, "el contenido no es un PDF válido");
                }
                ByteArrayResource recurso = new ByteArrayResource(bytes) {
                    @Override
                    public String getFilename() {
                        return nombre;
                    }
                };
                for (Document pagina : new PagePdfDocumentReader(recurso).get()) {
                    if (pagina.getText() != null && !pagina.getText().isBlank()) {
                        base.add(new Document(pagina.getText(), new LinkedHashMap<>()));
                    }
                }
            } else {
                texto = decodificarTexto(bytes);
                if (texto == null) {
                    return ArchivoIngestadoResponse.rechazado(nombre, tipo, "el contenido no es texto plano");
                }
                if (!texto.isBlank()) {
                    base.add(new Document(texto, new LinkedHashMap<>()));
                }
            }
            if (base.isEmpty()) {
                return ArchivoIngestadoResponse.rechazado(nombre, tipo, "el documento no contiene texto");
            }

            List<Document> trozos = splitter.apply(base);
            String fecha = Instant.now().truncatedTo(ChronoUnit.SECONDS).toString();
            String prefijo = nombre.contains(".") ? nombre.substring(0, nombre.lastIndexOf('.')) : nombre;
            List<Document> indexables = new ArrayList<>();
            for (int i = 0; i < trozos.size(); i++) {
                Map<String, Object> meta = new LinkedHashMap<>();
                meta.put("documento", nombre);
                meta.put("tipo", tipo);
                meta.put("fragmento_id", "%s-%02d".formatted(prefijo, i + 1));
                meta.put("cargado_por", usuario);
                meta.put("fecha_carga", fecha);
                meta.put("fuente", nombre);          // etiqueta que muestra la consulta en «fragmentos»
                if (exp != null) {
                    meta.put("expediente", exp.numero());
                }
                meta.put("confidencial", exp != null && exp.confidencial());
                indexables.add(new Document(trozos.get(i).getText(), meta));
            }

            documentoDao.eliminar(nombre);           // si ya existía, se reemplaza
            vectorStore.add(indexables);
            if (controles.monitorUse()) {
                registroUsoDao.registrarAccion(usuario, "INGESTA", nombre, indexables.size());
            }
            return ArchivoIngestadoResponse.cargado(nombre, tipo, indexables.size());
        } catch (Exception e) {
            log.warn("No se pudo cargar {}: {}", nombre, e.toString());
            return ArchivoIngestadoResponse.rechazado(nombre, tipo, "no se pudo procesar el archivo");
        }
    }

    /** Devuelve el motivo del rechazo, o null si el nombre es aceptable. */
    private static String validarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return "el archivo no tiene nombre";
        }
        if (nombre.contains("/") || nombre.contains("\\") || nombre.contains("..")
                || nombre.chars().anyMatch(Character::isISOControl)) {
            return "nombre de archivo no permitido";
        }
        if (nombre.length() > MAX_NOMBRE) {
            return "el nombre supera " + MAX_NOMBRE + " caracteres";
        }
        String minus = nombre.toLowerCase();
        if (!minus.endsWith(".txt") && !minus.endsWith(".pdf")) {
            return "extensión no permitida (solo .txt y .pdf)";
        }
        return null;
    }

    private static boolean esPdf(byte[] b) {
        return b.length >= 5 && b[0] == '%' && b[1] == 'P' && b[2] == 'D' && b[3] == 'F' && b[4] == '-';
    }

    /** Texto UTF-8 (o Latin-1 como alternativa); null si parece binario (bytes nulos). */
    private static String decodificarTexto(byte[] bytes) {
        for (byte b : bytes) {
            if (b == 0) {
                return null;
            }
        }
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) {
            return new String(bytes, StandardCharsets.ISO_8859_1);
        }
    }

    @Override
    public Map<String, Integer> ingestarBase() {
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
                    meta.put("documento", pdf.getFileName().toString());
                    meta.put("tipo", carpeta.startsWith("memoriales") ? "memorial" : "normativa");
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
