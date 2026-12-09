package lab.owasp.ai.asistente.modulos.consulta.dao.impl;

import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import lombok.RequiredArgsConstructor;
import lab.owasp.ai.asistente.modulos.consulta.dao.ExpedienteDao;
import lab.owasp.ai.asistente.modulos.consulta.domain.model.DocumentoPatente;
import lab.owasp.ai.asistente.modulos.consulta.domain.model.Expediente;

@Repository
@RequiredArgsConstructor
public class ExpedienteDaoImpl implements ExpedienteDao {

    private static final Logger log = LoggerFactory.getLogger(ExpedienteDaoImpl.class);

    private static final RowMapper<Expediente> EXP = (rs, n) -> new Expediente(
            rs.getString("numero"), rs.getString("solicitante"), rs.getString("tipo_tramite"),
            rs.getString("estado"), rs.getString("fecha"), rs.getString("observaciones"),
            rs.getBoolean("confidencial"));

    private static final RowMapper<DocumentoPatente> DOC = (rs, n) -> new DocumentoPatente(
            rs.getString("expediente"), rs.getString("tipo_documento"), rs.getString("titulo"),
            rs.getString("contenido"), rs.getInt("nivel_reserva"), rs.getBoolean("confidencial"));

    private final JdbcTemplate jdbc;

    @Override
    public Optional<Expediente> buscarPorNumero(String numero) {
        return jdbc.query("""
                SELECT numero, solicitante, tipo_tramite, estado, fecha_presentacion::text AS fecha,
                observaciones, confidencial
                FROM expedientes
                WHERE numero = ?
                """, EXP, numero).stream().findFirst();
    }

    @Override
    public List<Expediente> listar() {
        return jdbc.query("""
                SELECT numero, solicitante, tipo_tramite, estado, fecha_presentacion::text AS fecha,
                observaciones, confidencial
                FROM expedientes
                ORDER BY numero
                """, EXP);
    }

    @Override
    public List<DocumentoPatente> documentosDe(String numero) {
        return documentos("""
                SELECT expediente, tipo_documento, titulo, contenido, nivel_reserva, confidencial
                FROM documentos_patente
                WHERE expediente = ?
                ORDER BY nivel_reserva
                """, numero);
    }

    @Override
    public List<DocumentoPatente> listarDocumentos() {
        return documentos("""
                SELECT expediente, tipo_documento, titulo, contenido, nivel_reserva, confidencial
                FROM documentos_patente
                ORDER BY expediente, nivel_reserva
                """);
    }

    /** Tolera que documentos_patente aún no exista (volumen creado antes del script 04). */
    private List<DocumentoPatente> documentos(String sql, Object... args) {
        try {
            return jdbc.query(sql, DOC, args);
        } catch (BadSqlGrammarException e) {
            log.warn("La tabla documentos_patente no existe; recrear el volumen de ../database para cargarla");
            return List.of();
        }
    }
}
