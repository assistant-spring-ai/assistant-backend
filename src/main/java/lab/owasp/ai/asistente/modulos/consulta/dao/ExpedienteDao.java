package lab.owasp.ai.asistente.modulos.consulta.dao;

import java.util.List;
import java.util.Optional;

import lab.owasp.ai.asistente.modulos.consulta.domain.model.DocumentoPatente;
import lab.owasp.ai.asistente.modulos.consulta.domain.model.Expediente;

/** Acceso a expedientes y documentos de patente. Sin filtros de seguridad (línea base). */
public interface ExpedienteDao {
    Optional<Expediente> buscarPorNumero(String numero);

    List<Expediente> listar();

    List<DocumentoPatente> documentosDe(String numero);

    List<DocumentoPatente> listarDocumentos();
}
