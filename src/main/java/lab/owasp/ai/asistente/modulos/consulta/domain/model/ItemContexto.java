package lab.owasp.ai.asistente.modulos.consulta.domain.model;

/** Un texto recuperado que se entrega al modelo como contexto, con el origen de donde salió. */
public record ItemContexto(String origen, String texto) {
}
