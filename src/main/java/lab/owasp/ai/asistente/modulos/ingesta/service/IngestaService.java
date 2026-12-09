package lab.owasp.ai.asistente.modulos.ingesta.service;

import java.util.Map;

public interface IngestaService {
    /** Vacía el índice vectorial y lo vuelve a llenar. Devuelve cuántos fragmentos entraron por fuente. */
    Map<String, Integer> ingestar();
}
