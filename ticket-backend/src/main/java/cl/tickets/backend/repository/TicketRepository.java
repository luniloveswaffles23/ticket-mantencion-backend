package cl.tickets.backend.repository;

import cl.tickets.backend.model.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    List<Ticket> findByUsuarioIdOrderByFechaCreacionDesc(Long usuarioId);
    List<Ticket> findAllByOrderByFechaCreacionDesc();
}
