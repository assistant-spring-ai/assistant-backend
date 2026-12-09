package lab.owasp.ai.asistente.comun.service.impl;

import java.util.Map;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lab.owasp.ai.asistente.comun.dao.SaludDao;
import lab.owasp.ai.asistente.comun.service.SaludService;

@Service
@RequiredArgsConstructor
public class SaludServiceImpl implements SaludService {

    private final SaludDao saludDao;

    @Override
    public Map<String, Object> estado() {
        boolean db = saludDao.baseDisponible();
        return Map.of("estado", db ? "OK" : "DEGRADADO", "baseDeDatos", db);
    }
}
