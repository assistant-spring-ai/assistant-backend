package lab.owasp.ai.asistente.comun.dao.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import lombok.RequiredArgsConstructor;
import lab.owasp.ai.asistente.comun.dao.SaludDao;

@Repository
@RequiredArgsConstructor
public class SaludDaoImpl implements SaludDao {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public boolean baseDisponible() {
        try {
            return Integer.valueOf(1).equals(jdbcTemplate.queryForObject("SELECT 1", Integer.class));
        } catch (Exception e) {
            return false;
        }
    }
}
