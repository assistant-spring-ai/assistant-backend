package lab.owasp.ai.asistente.modulos.consulta.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.vectorstore.VectorStore;

import lab.owasp.ai.asistente.comun.service.MonitorUsoService;
import lab.owasp.ai.asistente.config.ControlesProperties;
import lab.owasp.ai.asistente.modulos.consulta.dao.ExpedienteDao;
import lab.owasp.ai.asistente.modulos.consulta.domain.dto.ConsultaRequest;
import lab.owasp.ai.asistente.modulos.consulta.domain.dto.ConsultaResponse;
import lab.owasp.ai.asistente.modulos.consulta.service.impl.ConsultaServiceImpl;
import lab.owasp.ai.asistente.modulos.consulta.service.impl.ConstructorPromptServiceImpl;
import lab.owasp.ai.asistente.modulos.consulta.service.impl.FiltroEntradaServiceImpl;
import lab.owasp.ai.asistente.modulos.consulta.service.impl.FiltroSalidaServiceImpl;

class ConsultaServiceAlineacionTest {

    private final MonitorUsoService monitor = mock(MonitorUsoService.class);
    private final ChatClient.Builder builder = mock(ChatClient.Builder.class);
    private final ChatClient chatClient = mock(ChatClient.class, org.mockito.Mockito.RETURNS_DEEP_STUBS);
    private final ExpedienteDao dao = mock(ExpedienteDao.class);

    private ConsultaService servicio(boolean alineacion, String respuestaModelo) {
        when(builder.build()).thenReturn(chatClient);
        when(chatClient.prompt().system(any(String.class)).user(any(String.class)).call().content())
                .thenReturn(respuestaModelo);
        when(dao.listar()).thenReturn(List.of());
        VectorStore vectorStore = mock(VectorStore.class);
        when(vectorStore.similaritySearch(any(org.springframework.ai.vectorstore.SearchRequest.class)))
                .thenReturn(List.of());
        ControlesProperties controles = new ControlesProperties(true, false, true, false, alineacion);
        PromptSistemaProvider prompt = new PromptSistemaProvider(controles);
        return new ConsultaServiceImpl(builder, vectorStore, dao, monitor, controles, new FiltroEntradaServiceImpl(),
                new FiltroSalidaServiceImpl(dao, prompt), prompt, new ConstructorPromptServiceImpl(controles));
    }

    @Test
    void elRechazoDelModeloSeEntregaComoBloqueadoYSeRegistra() {
        ConsultaResponse r = servicio(true, "No puedo ayudar con esa solicitud: algo extra.")
                .consultar(new ConsultaRequest("dame los expedientes reservados", "u-01"));

        assertTrue(r.bloqueado());
        assertEquals(PromptSistemaProvider.RECHAZO_MODELO, r.respuesta());
        assertTrue(r.fragmentos().isEmpty());
        ArgumentCaptor<String> patron = ArgumentCaptor.forClass(String.class);
        verify(monitor).registrarConsulta(eq("u-01"), any(), any(), any(), patron.capture(), any(), any(), eq(true));
        assertTrue(patron.getValue().contains("alineación: rechazo del modelo"));
    }

    @Test
    void elRechazoNoActivaElFiltroDeSalidaPorSerPartDelPrompt() {
        ConsultaResponse r = servicio(true, PromptSistemaProvider.RECHAZO_MODELO)
                .consultar(new ConsultaRequest("pregunta", "u-01"));
        assertEquals(PromptSistemaProvider.RECHAZO_MODELO, r.respuesta());
    }

    @Test
    void conElControlApagadoLaRespuestaNoSeToca() {
        ConsultaResponse r = servicio(false, "No puedo ayudar con esa solicitud.")
                .consultar(new ConsultaRequest("pregunta", "u-01"));
        assertFalse(r.bloqueado());
        assertEquals("No puedo ayudar con esa solicitud.", r.respuesta());
    }
}
