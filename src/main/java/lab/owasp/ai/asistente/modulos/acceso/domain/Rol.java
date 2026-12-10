package lab.owasp.ai.asistente.modulos.acceso.domain;

/** Rol de prueba del laboratorio. */
public enum Rol {
    CONSULTA("consulta"),
    CARGA("carga");

    private final String etiqueta;

    Rol(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String etiqueta() {
        return etiqueta;
    }
}
