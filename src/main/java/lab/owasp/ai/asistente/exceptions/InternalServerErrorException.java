package lab.owasp.ai.asistente.exceptions;

public class InternalServerErrorException extends RuntimeException {

    public InternalServerErrorException(String mensaje) {
        super(mensaje);
    }
}
