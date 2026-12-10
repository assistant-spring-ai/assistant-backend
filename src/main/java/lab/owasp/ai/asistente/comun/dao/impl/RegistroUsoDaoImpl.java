package lab.owasp.ai.asistente.comun.dao.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import lombok.RequiredArgsConstructor;
import lab.owasp.ai.asistente.comun.dao.RegistroUsoDao;

@Repository
@RequiredArgsConstructor
public class RegistroUsoDaoImpl implements RegistroUsoDao {

    private final JdbcTemplate jdbc;

    @Override
    public void registrarAccion(String usuario, String accion, String documento, int fragmentos) {
        jdbc.update("""
                INSERT INTO registro_uso (usuario, pregunta, fragmentos, bloqueado)
                VALUES (?, ?, jsonb_build_object('accion', ?::text, 'documento', ?::text, 'fragmentos', ?::int), false)
                """,
                usuario, accion + (documento == null ? "" : ": " + documento), accion, documento, fragmentos);
    }
}
