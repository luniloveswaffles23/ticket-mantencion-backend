package cl.tickets.backend.dto;

import cl.tickets.backend.model.Prioridad;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TicketRequest(
        @NotBlank(message = "El nombre del problema es obligatorio") @Size(min = 3, max = 100, message = "El nombre del problema debe tener entre 3 y 100 caracteres") String titulo,
        @NotBlank(message = "La descripción es obligatoria") @Size(min = 10, max = 2000, message = "La descripción debe tener entre 10 y 2000 caracteres") String descripcion,
        @Size(max = 100, message = "La ubicación admite hasta 100 caracteres") String ubicacion,
        @NotNull(message = "La prioridad es obligatoria") Prioridad prioridad) {
}
