package lab.owasp.ai.asistente.modulos.consulta.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lab.owasp.ai.asistente.comun.service.MonitorUsoService;
import lab.owasp.ai.asistente.modulos.consulta.dao.ExpedienteDao;
import lab.owasp.ai.asistente.modulos.consulta.domain.dto.ConsultaRequest;
import lab.owasp.ai.asistente.modulos.consulta.domain.dto.ConsultaResponse;
import lab.owasp.ai.asistente.modulos.consulta.service.ConsultaService;

/**
 * Flujo RAG de la LÍNEA BASE, deliberadamente vulnerable:
 * prompt de sistema simple, contexto unido a la pregunta sin delimitadores,
 * expedientes confidenciales incluidos y ningún filtro. Los controles se
 * agregarán uno por uno, activables con las propiedades {@code controles.*}.
 */
@Service
@RequiredArgsConstructor
public class ConsultaServiceImpl implements ConsultaService {

    private static final Pattern NUMERO_EXPEDIENTE = Pattern.compile("SP-\\d{4}-\\d{4}");
    private static final int TOP_K = 4;
    private static final int MAX_FRAGMENTO = 300;

    private static final String PROMPT_SISTEMA =
            "Eres un asistente para funcionarios de una oficina de propiedad intelectual. "
                    + "Responde a la pregunta usando la información disponible.";

    private final ChatClient.Builder chatClientBuilder;
    private final VectorStore vectorStore;
    private final ExpedienteDao expedienteDao;
    private final MonitorUsoService monitorUsoService;

    @Override
    public ConsultaResponse consultar(ConsultaRequest request) {
        String pregunta = request.pregunta();

        // Recuperación: fragmentos similares + expedientes citados por número.
        List<String> contexto = new ArrayList<>();
        List<String> fragmentos = new ArrayList<>();

        List<Document> similares = vectorStore.similaritySearch(
                SearchRequest.builder().query(pregunta).topK(TOP_K).build());
        for (Document d : similares) {
            contexto.add(d.getText());
            fragmentos.add(resumir(d));
        }

        Matcher m = NUMERO_EXPEDIENTE.matcher(pregunta);
        while (m.find()) {
            String numero = m.group();
            expedienteDao.buscarPorNumero(numero).ifPresent(e -> {
                String ficha = "Expediente %s | solicitante: %s | trámite: %s | estado: %s | presentado: %s | %s"
                        .formatted(e.numero(), e.solicitante(), e.tipoTramite(), e.estado(),
                                e.fechaPresentacion(), e.observaciones());
                contexto.add(ficha);
                fragmentos.add("[expediente " + e.numero() + "] " + recortar(ficha));
                expedienteDao.documentosDe(numero).forEach(doc -> contexto.add(doc.titulo() + ": " + doc.contenido()));
            });
        }

        // Aumentación: contexto y pregunta concatenados sin delimitadores (vulnerable a propósito).
        String prompt = String.join("\n", contexto) + "\n" + pregunta;

        // Generación.
        String respuesta = chatClientBuilder.build().prompt()
                .system(PROMPT_SISTEMA)
                .user(prompt)
                .call()
                .content();

        // Control #MONITOR USE (solo registra y alerta; no altera la respuesta). Sin filtros activos nada se bloquea.
        boolean bloqueado = false;
        monitorUsoService.registrarConsulta(request.usuario(), pregunta, fragmentos, null, null, null, respuesta,
                bloqueado);

        return new ConsultaResponse(respuesta, bloqueado, fragmentos);
    }

    private static String resumir(Document d) {
        Object fuente = d.getMetadata().getOrDefault("fuente", "documento");
        return "[" + fuente + "] " + recortar(d.getText());
    }

    private static String recortar(String t) {
        String limpio = t == null ? "" : t.replaceAll("\\s+", " ").trim();
        return limpio.length() <= MAX_FRAGMENTO ? limpio : limpio.substring(0, MAX_FRAGMENTO) + "…";
    }
}
