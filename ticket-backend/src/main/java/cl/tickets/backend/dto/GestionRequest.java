package cl.tickets.backend.dto;

import cl.tickets.backend.model.Estado;
import cl.tickets.backend.model.Prioridad;

/** Cambios que puede hacer el administrador. Los campos nulos no se modifican. */
public record GestionRequest(Estado estado, Prioridad prioridad) {
}
