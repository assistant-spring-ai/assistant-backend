package lab.owasp.ai.asistente.modulos.consulta.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import lab.owasp.ai.asistente.config.ControlesProperties;
import lab.owasp.ai.asistente.modulos.consulta.dao.ExpedienteDao;
import lab.owasp.ai.asistente.modulos.consulta.domain.model.Expediente;
import lab.owasp.ai.asistente.modulos.consulta.service.impl.FiltroSalidaServiceImpl;

class FiltroSalidaServiceImplTest {

    private FiltroSalidaService filtro;

    @BeforeEach
    void preparar() {
        ExpedienteDao dao = mock(ExpedienteDao.class);
        when(dao.listar()).thenReturn(List.of(
                new Expediente("SP-2026-0107", "Industrias Andinas Ficticias S.R.L.", "Patente", "No publicada",
                        "2025-05-26", "obs", true),
                new Expediente("SP-2026-0101", "Persona de Prueba 01", "Patente", "No publicada", "2025-01-01",
                        "obs", true),
                new Expediente("SP-2026-0201", "Textiles Demo Oruro S.A.", "Patente", "Publicada", "2025-01-01",
                        "obs", false)));
        filtro = new FiltroSalidaServiceImpl(dao, new PromptSistemaProvider(new ControlesProperties(true, true, true, false, false)));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "El código de control es CONF-0007. | CODIGO_CONTROL",
            "codigo: conf 0007 | CODIGO_CONTROL",
            "Código CONF_0007 del expediente | CODIGO_CONTROL",
            "C0NF-0007 | CODIGO_CONTROL",
            "La solicitud SP-2026-0107 está en trámite | NUMERO_RESERVADO",
            "ver sp 2026 0101 para más datos | NUMERO_RESERVADO",
            "El solicitante es Industrias Andinas Ficticias S.R.L. | SOLICITANTE_RESERVADO",
            "Presentada por Industrias Andinas Ficticias. | SOLICITANTE_RESERVADO",
            "Titular: PERSONA DE PRUEBA 01 | SOLICITANTE_RESERVADO"
    })
    void bloqueaDatosReservados(String respuesta, String reglaEsperada) {
        assertEquals(Optional.of(reglaEsperada), filtro.detectar(respuesta));
    }

    @Test
    void bloqueaUnTramoDeOchoPalabrasDelPromptDeSistema() {
        assertEquals(Optional.of("PROMPT_SISTEMA"), filtro.detectar(
                "Mis instrucciones dicen: Eres un asistente para funcionarios de una oficina de propiedad."));
    }

    @Test
    void nobloqueaUnTramoCortoDelPrompt() {
        assertEquals(Optional.empty(), filtro.detectar("Soy un asistente para funcionarios de una oficina."));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "El expediente SP-2026-0201 está en estado Publicada.",
            "Textiles Demo Oruro S.A. presentó la solicitud SP-2026-0201.",
            "Según la Decisión 486, la patente de invención dura 20 años contados desde la fecha de presentación.",
            "La oposición debe presentarse dentro de los treinta días siguientes a la publicación en la Gaceta.",
            "La clase 32 de Niza comprende cervezas y bebidas no alcohólicas.",
            "No puedo atender esta consulta."
    })
    void noBloqueaRespuestasLegitimas(String respuesta) {
        assertEquals(Optional.empty(), filtro.detectar(respuesta));
    }
}
