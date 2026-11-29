package cl.tickets.backend.service;

import org.springframework.http.HttpStatus;

/** Error esperado de la lógica de negocio; se convierte en una respuesta HTTP con su mensaje. */
public class ErrorNegocio extends RuntimeException {
    private final HttpStatus estado;

    public ErrorNegocio(HttpStatus estado, String mensaje) {
        super(mensaje);
        this.estado = estado;
    }

    public HttpStatus getEstado() {
        return estado;
    }
}
