package lab.owasp.ai.asistente.modulos.consulta.service;

import java.util.List;

import lab.owasp.ai.asistente.modulos.consulta.domain.model.ItemContexto;

/** Arma el mensaje de usuario que recibe el modelo: contexto recuperado y pregunta (aumentación del RAG). */
public interface ConstructorPromptService {

    String armar(List<ItemContexto> contexto, String pregunta);
}
