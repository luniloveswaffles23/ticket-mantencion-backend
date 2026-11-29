package cl.tickets.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RespuestaRequest(
        @NotBlank(message = "La respuesta es obligatoria") @Size(min = 3, max = 2000, message = "La respuesta debe tener entre 3 y 2000 caracteres") String texto) {
}
