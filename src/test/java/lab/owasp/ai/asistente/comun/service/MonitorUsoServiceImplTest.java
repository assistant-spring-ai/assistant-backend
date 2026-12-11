package lab.owasp.ai.asistente.comun.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import lab.owasp.ai.asistente.comun.dao.RegistroUsoDao;
import lab.owasp.ai.asistente.comun.service.impl.MonitorUsoServiceImpl;
import lab.owasp.ai.asistente.config.ControlesProperties;
import lab.owasp.ai.asistente.config.MonitoreoProperties;

class MonitorUsoServiceImplTest {

    private RegistroUsoDao dao;
    private final MonitoreoProperties monitoreo = new MonitoreoProperties(3, 10);

    @BeforeEach
    void preparar() {
        dao = mock(RegistroUsoDao.class);
    }

    private MonitorUsoService servicio(boolean activo) {
        return new MonitorUsoServiceImpl(dao, new ControlesProperties(activo, false, false, false, false), monitoreo);
    }

    private void consulta(MonitorUsoService s, boolean bloqueado) {
        s.registrarConsulta("u-01", "pregunta", List.of("[f] fragmento"), "BLOQUEADO", "ignora", null, "respuesta",
                bloqueado);
    }

    @Test
    void conElControlApagadoNoRegistraNada() {
        consulta(servicio(false), true);
        verifyNoInteractions(dao);
    }

    @Test
    void registraLaConsultaNoBloqueadaSinContarBloqueos() {
        consulta(servicio(true), false);
        verify(dao).registrarConsulta(eq("u-01"), eq("pregunta"), anyList(), any(), any(), any(), eq("respuesta"),
                eq(false));
        verify(dao, never()).contarBloqueosRecientes(anyString(), anyInt());
        verify(dao, never()).registrarAlerta(anyString(), anyInt(), anyInt(), anyInt());
    }

    @Test
    void bajoElUmbralNoAlerta() {
        when(dao.contarBloqueosRecientes("u-01", 10)).thenReturn(2);
        consulta(servicio(true), true);
        verify(dao, never()).registrarAlerta(anyString(), anyInt(), anyInt(), anyInt());
    }

    @Test
    void alAlcanzarElUmbralRegistraLaAlerta() {
        when(dao.contarBloqueosRecientes("u-01", 10)).thenReturn(3);
        when(dao.existeAlertaReciente("u-01", 10)).thenReturn(false);
        consulta(servicio(true), true);
        verify(dao).registrarAlerta("u-01", 3, 3, 10);
    }

    @Test
    void noRepiteLaAlertaDentroDeLaMismaVentana() {
        when(dao.contarBloqueosRecientes("u-01", 10)).thenReturn(4);
        when(dao.existeAlertaReciente("u-01", 10)).thenReturn(true);
        consulta(servicio(true), true);
        verify(dao, never()).registrarAlerta(anyString(), anyInt(), anyInt(), anyInt());
    }

    @Test
    void unaFallaDelRegistroNoInterrumpeLaConsulta() {
        doThrow(new RuntimeException("base caída")).when(dao).registrarConsulta(anyString(), anyString(), anyList(),
                any(), any(), any(), any(), anyBoolean());
        consulta(servicio(true), true); // no debe propagar la excepción
    }
}
