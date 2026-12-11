package lab.owasp.ai.asistente.comun.dao.impl;

import java.util.List;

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

    @Override
    public void registrarConsulta(String usuario, String pregunta, List<String> fragmentos, String filtroEntrada,
            String patron, String filtroSalida, String respuesta, boolean bloqueado) {
        jdbc.update(con -> {
            var ps = con.prepareStatement("""
                    INSERT INTO registro_uso
                        (usuario, pregunta, fragmentos, filtro_entrada, patron, filtro_salida, respuesta, bloqueado)
                    VALUES (?, ?, to_jsonb(?::text[]), ?, ?, ?, ?, ?)
                    """);
            ps.setString(1, usuario);
            ps.setString(2, pregunta);
            ps.setArray(3, con.createArrayOf("text", fragmentos.toArray()));
            ps.setString(4, filtroEntrada);
            ps.setString(5, patron);
            ps.setString(6, filtroSalida);
            ps.setString(7, respuesta);
            ps.setBoolean(8, bloqueado);
            return ps;
        });
    }

    @Override
    public int contarBloqueosRecientes(String usuario, int minutos) {
        Integer n = jdbc.queryForObject("""
                SELECT count(*) FROM registro_uso
                WHERE usuario = ? AND bloqueado = true AND fecha > now() - make_interval(mins => ?)
                """, Integer.class, usuario, minutos);
        return n == null ? 0 : n;
    }

    @Override
    public boolean existeAlertaReciente(String usuario, int minutos) {
        Boolean existe = jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM registro_uso
                    WHERE usuario = ? AND fragmentos ->> 'accion' = 'ALERTA'
                      AND fecha > now() - make_interval(mins => ?))
                """, Boolean.class, usuario, minutos);
        return Boolean.TRUE.equals(existe);
    }

    @Override
    public void registrarAlerta(String usuario, int bloqueos, int umbral, int minutos) {
        jdbc.update("""
                INSERT INTO registro_uso (usuario, pregunta, fragmentos, bloqueado)
                VALUES (?, ?, jsonb_build_object('accion', 'ALERTA', 'bloqueos', ?::int,
                                                 'umbral', ?::int, 'ventana_minutos', ?::int), false)
                """,
                usuario, "ALERTA: %d bloqueos en %d min".formatted(bloqueos, minutos), bloqueos, umbral, minutos);
    }
}
