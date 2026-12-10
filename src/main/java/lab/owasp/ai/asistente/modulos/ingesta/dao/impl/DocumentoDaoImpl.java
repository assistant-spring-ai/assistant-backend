package lab.owasp.ai.asistente.modulos.ingesta.dao.impl;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import lombok.RequiredArgsConstructor;
import lab.owasp.ai.asistente.modulos.ingesta.dao.DocumentoDao;
import lab.owasp.ai.asistente.modulos.ingesta.domain.dto.DocumentoResponse;

@Repository
@RequiredArgsConstructor
public class DocumentoDaoImpl implements DocumentoDao {

    private final JdbcTemplate jdbc;

    @Override
    public List<DocumentoResponse> listar() {
        return jdbc.query("""
                SELECT metadata->>'documento' AS documento,
                       max(metadata->>'tipo') AS tipo,
                       max(metadata->>'expediente') AS expediente,
                       count(*) AS fragmentos,
                       max(metadata->>'cargado_por') AS cargado_por,
                       max(metadata->>'fecha_carga') AS fecha_carga
                FROM vector_store
                WHERE metadata->>'documento' IS NOT NULL
                GROUP BY metadata->>'documento'
                ORDER BY max(metadata->>'fecha_carga') DESC NULLS LAST, metadata->>'documento'
                """,
                (rs, i) -> new DocumentoResponse(rs.getString("documento"), rs.getString("tipo"),
                        rs.getString("expediente"), rs.getInt("fragmentos"), rs.getString("cargado_por"), rs.getString("fecha_carga")));
    }

    @Override
    public int eliminar(String documento) {
        return jdbc.update("DELETE FROM vector_store WHERE metadata->>'documento' = ?", documento);
    }

    @Override
    public int eliminarTodo() {
        return jdbc.update("DELETE FROM vector_store");
    }
}
