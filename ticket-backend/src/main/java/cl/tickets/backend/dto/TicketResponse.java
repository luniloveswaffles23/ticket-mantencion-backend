package cl.tickets.backend.dto;

import cl.tickets.backend.model.Estado;
import cl.tickets.backend.model.Prioridad;
import cl.tickets.backend.model.Ticket;

public record TicketResponse(
        Long id,
        Long usuarioId,
        String autor,
        String titulo,
        String descripcion,
        String ubicacion,
        Prioridad prioridad,
        Estado estado,
        boolean tieneImagen,
        boolean tieneDocumento,
        String documentoNombre,
        String documentoTipo,
        long fechaCreacion,
        long fechaActualizacion,
        String respuesta,
        Long fechaRespuesta,
        boolean respuestaLeida) {

    public static TicketResponse de(Ticket t) {
        return new TicketResponse(t.getId(), t.getUsuarioId(), t.getAutor(), t.getTitulo(), t.getDescripcion(),
                t.getUbicacion(), t.getPrioridad(), t.getEstado(), t.isTieneImagen(), t.isTieneDocumento(),
                t.getDocumentoNombre(), t.getDocumentoTipo(), t.getFechaCreacion(), t.getFechaActualizacion(),
                t.getRespuesta(), t.getFechaRespuesta(), t.isRespuestaLeida());
    }
}
