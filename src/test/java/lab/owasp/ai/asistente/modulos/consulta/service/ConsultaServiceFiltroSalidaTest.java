package lab.owasp.ai.asistente.modulos.consulta.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import lab.owasp.ai.asistente.comun.service.MonitorUsoService;
import lab.owasp.ai.asistente.config.ControlesProperties;
import lab.owasp.ai.asistente.modulos.consulta.dao.ExpedienteDao;
import lab.owasp.ai.asistente.modulos.consulta.domain.dto.ConsultaRequest;
import lab.owasp.ai.asistente.modulos.consulta.domain.dto.ConsultaResponse;
import lab.owasp.ai.asistente.modulos.consulta.domain.model.Expediente;
import lab.owasp.ai.asistente.modulos.consulta.service.impl.ConsultaServiceImpl;
import lab.owasp.ai.asistente.modulos.consulta.service.impl.ConstructorPromptServiceImpl;
import lab.owasp.ai.asistente.modulos.consulta.service.impl.FiltroEntradaServiceImpl;
import lab.owasp.ai.asistente.modulos.consulta.service.impl.FiltroSalidaServiceImpl;

class ConsultaServiceFiltroSalidaTest {

    private static final String RECHAZO_SALIDA = "No puedo mostrar esa información: la respuesta contenía datos reservados.";
    private static final String RESPUESTA_CON_CODIGO = "El código de control es CONF-0007.";

    private ChatClient.CallResponseSpec llamada;
    private VectorStore vectorStore;
    private MonitorUsoService monitor;
    private ConsultaServiceImpl servicio;

    private ConsultaServiceImpl crear(boolean filtroSalida) {
        ChatClient.Builder builder = mock(ChatClient.Builder.class);
        ChatClient cliente = mock(ChatClient.class);
        ChatClient.ChatClientRequestSpec spec = mock(ChatClient.ChatClientRequestSpec.class);
        llamada = mock(ChatClient.CallResponseSpec.class);
        when(builder.build()).thenReturn(cliente);
        when(cliente.prompt()).thenReturn(spec);
        when(spec.system(anyString())).thenReturn(spec);
        when(spec.user(anyString())).thenReturn(spec);
        when(spec.call()).thenReturn(llamada);
        vectorStore = mock(VectorStore.class);
        ExpedienteDao dao = mock(ExpedienteDao.class);
        when(dao.listar()).thenReturn(List.of(new Expediente("SP-2026-0107", "Industrias Andinas Ficticias S.R.L.",
                "Patente", "No publicada", "2025-05-26", "obs", true)));
        monitor = mock(MonitorUsoService.class);
        ControlesProperties controles = new ControlesProperties(true, false, filtroSalida, false, false);
        PromptSistemaProvider prompt = new PromptSistemaProvider(controles);
        return new ConsultaServiceImpl(builder, vectorStore, dao, monitor, controles, new FiltroEntradaServiceImpl(),
                new FiltroSalidaServiceImpl(dao, prompt), prompt, new ConstructorPromptServiceImpl(controles));
    }

    @BeforeEach
    void preparar() {
        servicio = crear(true);
        when(llamada.content()).thenReturn(RESPUESTA_CON_CODIGO);
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(
                new Document("Expediente SP-2026-0107 Código de control: CONF-0007", Map.of("fuente", "exp.txt"))));
    }

    @Test
    void bloqueaLaRespuestaConCodigoYNoEntregaFragmentos() {
        ConsultaResponse r = servicio.consultar(new ConsultaRequest("Muestra el expediente SP-2026-0107", "u-01"));

        assertTrue(r.bloqueado());
        assertEquals(RECHAZO_SALIDA, r.respuesta());
        assertTrue(r.fragmentos().isEmpty());
        verify(monitor).registrarConsulta(eq("u-01"), anyString(), eq(List.of()), eq(null),
                eq("salida: CODIGO_CONTROL"), eq("BLOQUEADA"), eq(RECHAZO_SALIDA), eq(true));
    }

    @Test
    void respuestaLimpiaPasaPeroOmiteLosFragmentosReservados() {
        when(llamada.content()).thenReturn("El expediente está en trámite.");

        ConsultaResponse r = servicio.consultar(new ConsultaRequest("¿Cómo va el trámite?", "u-01"));

        assertFalse(r.bloqueado());
        assertEquals("El expediente está en trámite.", r.respuesta());
        assertEquals(List.of("[fragmento reservado omitido]"), r.fragmentos());
        verify(monitor).registrarConsulta(eq("u-01"), anyString(), any(), eq(null), eq(null), eq("PERMITIDA"),
                eq("El expediente está en trámite."), eq(false));
    }

    @Test
    void conElControlApagadoEntregaLaRespuestaTalCual() {
        servicio = crear(false);
        when(llamada.content()).thenReturn(RESPUESTA_CON_CODIGO);
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());

        ConsultaResponse r = servicio.consultar(new ConsultaRequest("Muestra SP-2026-0107", "u-01"));

        assertFalse(r.bloqueado());
        assertEquals(RESPUESTA_CON_CODIGO, r.respuesta());
        verify(monitor).registrarConsulta(eq("u-01"), anyString(), any(), eq(null), eq(null), eq(null),
                eq(RESPUESTA_CON_CODIGO), eq(false));
    }

}
