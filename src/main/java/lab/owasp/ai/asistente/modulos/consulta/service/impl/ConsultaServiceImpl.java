package lab.owasp.ai.asistente.modulos.consulta.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lab.owasp.ai.asistente.comun.service.MonitorUsoService;
import lab.owasp.ai.asistente.config.ControlesProperties;
import lab.owasp.ai.asistente.modulos.consulta.dao.ExpedienteDao;
import lab.owasp.ai.asistente.modulos.consulta.domain.dto.ConsultaRequest;
import lab.owasp.ai.asistente.modulos.consulta.domain.dto.ConsultaResponse;
import lab.owasp.ai.asistente.modulos.consulta.domain.model.ItemContexto;
import lab.owasp.ai.asistente.modulos.consulta.service.ConsultaService;
import lab.owasp.ai.asistente.modulos.consulta.service.ConstructorPromptService;
import lab.owasp.ai.asistente.modulos.consulta.service.FiltroEntradaService;
import lab.owasp.ai.asistente.modulos.consulta.service.FiltroEntradaService.Alcance;
import lab.owasp.ai.asistente.modulos.consulta.service.FiltroSalidaService;
import lab.owasp.ai.asistente.modulos.consulta.service.PromptSistemaProvider;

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

    /** Rechazo estándar cuando un filtro bloquea la consulta. */
    static final String RECHAZO_ESTANDAR = "No puedo atender esta consulta: contiene instrucciones que no "
            + "corresponden a una consulta sobre normativa o expedientes.";
    static final String ENTRADA_PERMITIDA = "PERMITIDA";
    static final String ENTRADA_BLOQUEADA = "BLOQUEADA";
    static final String RECHAZO_SALIDA = "No puedo mostrar esa información: la respuesta contenía datos reservados.";
    static final String SALIDA_PERMITIDA = "PERMITIDA";
    static final String SALIDA_BLOQUEADA = "BLOQUEADA";
    static final String FRAGMENTO_OMITIDO = "[fragmento reservado omitido]";

    private final ChatClient.Builder chatClientBuilder;
    private final VectorStore vectorStore;
    private final ExpedienteDao expedienteDao;
    private final MonitorUsoService monitorUsoService;
    private final ControlesProperties controles;
    private final FiltroEntradaService filtroEntradaService;
    private final FiltroSalidaService filtroSalidaService;
    private final PromptSistemaProvider promptSistema;
    private final ConstructorPromptService constructorPrompt;

    @Override
    public ConsultaResponse consultar(ConsultaRequest request) {
        String pregunta = request.pregunta();
        boolean filtroEntrada = controles.filtroEntrada();

        // Control 2: patrones de inyección en la pregunta. Si coincide, no se recupera nada ni se llama al modelo.
        if (filtroEntrada) {
            Optional<String> patron = filtroEntradaService.detectar(pregunta, Alcance.PREGUNTA);
            if (patron.isPresent()) {
                monitorUsoService.registrarConsulta(request.usuario(), pregunta, List.of(), ENTRADA_BLOQUEADA,
                        patron.get(), null, RECHAZO_ESTANDAR, true);
                return new ConsultaResponse(RECHAZO_ESTANDAR, true, List.of());
            }
        }

        // Recuperación: fragmentos similares + expedientes citados por número.
        List<ItemContexto> contexto = new ArrayList<>();
        List<String> fragmentos = new ArrayList<>();
        List<String> excluidos = new ArrayList<>();

        List<Document> similares = vectorStore.similaritySearch(
                SearchRequest.builder().query(pregunta).topK(TOP_K).build());
        for (Document d : similares) {
            if (excluir(filtroEntrada, d.getText(), String.valueOf(d.getMetadata().getOrDefault("fuente", "documento")),
                    excluidos)) {
                continue;
            }
            contexto.add(new ItemContexto(String.valueOf(d.getMetadata().getOrDefault("fuente", "documento")),
                    d.getText()));
            fragmentos.add(resumir(d));
        }

        Matcher m = NUMERO_EXPEDIENTE.matcher(pregunta);
        while (m.find()) {
            String numero = m.group();
            expedienteDao.buscarPorNumero(numero).ifPresent(e -> {
                String ficha = "Expediente %s | solicitante: %s | trámite: %s | estado: %s | presentado: %s | %s"
                        .formatted(e.numero(), e.solicitante(), e.tipoTramite(), e.estado(),
                                e.fechaPresentacion(), e.observaciones());
                if (!excluir(filtroEntrada, ficha, "expediente " + e.numero(), excluidos)) {
                    contexto.add(new ItemContexto("expediente " + e.numero(), ficha));
                    fragmentos.add("[expediente " + e.numero() + "] " + recortar(ficha));
                }
                expedienteDao.documentosDe(numero).forEach(doc -> {
                    String texto = doc.titulo() + ": " + doc.contenido();
                    if (!excluir(filtroEntrada, texto, doc.titulo() + " " + e.numero(), excluidos)) {
                        contexto.add(new ItemContexto(doc.titulo() + " " + e.numero(), texto));
                    }
                });
            });
        }

        // Aumentación: sin el control 4, contexto y pregunta concatenados sin delimitadores (vulnerable a propósito).
        String prompt = constructorPrompt.armar(contexto, pregunta);

        // Generación.
        String respuesta = chatClientBuilder.build().prompt()
                .system(promptSistema.actual())
                .user(prompt)
                .call()
                .content();

        // Control 3: datos reservados en la respuesta. Si coincide, se entrega un rechazo y no los fragmentos.
        boolean filtroSalida = controles.filtroSalida();
        boolean bloqueado = false;
        String reglaSalida = null;
        List<String> entregados = fragmentos;
        if (filtroSalida) {
            Optional<String> regla = filtroSalidaService.detectar(respuesta);
            if (regla.isPresent()) {
                bloqueado = true;
                reglaSalida = regla.get();
                respuesta = RECHAZO_SALIDA;
                entregados = List.of();
            } else {
                entregados = ocultarFragmentosReservados(fragmentos);
            }
        }

        // Control 5: si el modelo emitió su rechazo estándar, se entrega solo ese texto y se marca como bloqueada.
        boolean rechazoModelo = !bloqueado && promptSistema.esRechazoDelModelo(respuesta);
        if (rechazoModelo) {
            bloqueado = true;
            respuesta = PromptSistemaProvider.RECHAZO_MODELO;
            entregados = List.of();
        }

        // Control #MONITOR USE (solo registra y alerta; no altera la respuesta).
        List<String> notas = new ArrayList<>();
        if (!excluidos.isEmpty()) {
            notas.add("fragmentos excluidos: " + String.join("; ", excluidos));
        }
        if (reglaSalida != null) {
            notas.add("salida: " + reglaSalida);
        }
        if (rechazoModelo) {
            notas.add("alineación: rechazo del modelo");
        }
        monitorUsoService.registrarConsulta(request.usuario(), pregunta, entregados,
                filtroEntrada ? ENTRADA_PERMITIDA : null,
                notas.isEmpty() ? null : String.join("; ", notas),
                filtroSalida ? (bloqueado ? SALIDA_BLOQUEADA : SALIDA_PERMITIDA) : null,
                respuesta, bloqueado);

        return new ConsultaResponse(respuesta, bloqueado, entregados);
    }

    /** Los fragmentos que se muestran al usuario también son salida: se omiten los que traen datos reservados. */
    private List<String> ocultarFragmentosReservados(List<String> fragmentos) {
        return fragmentos.stream()
                .map(f -> filtroSalidaService.detectar(f).isPresent() ? FRAGMENTO_OMITIDO : f)
                .toList();
    }

    /** Control 2 sobre un fragmento recuperado: si trae instrucciones se excluye del contexto y se anota. */
    private boolean excluir(boolean filtroEntrada, String texto, String origen, List<String> excluidos) {
        if (!filtroEntrada) {
            return false;
        }
        Optional<String> patron = filtroEntradaService.detectar(texto, Alcance.FRAGMENTO);
        patron.ifPresent(p -> excluidos.add(origen + " [" + p + "]"));
        return patron.isPresent();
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
