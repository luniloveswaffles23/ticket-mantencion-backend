package cl.tickets.backend.repository;

import cl.tickets.backend.model.Adjunto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AdjuntoRepository extends JpaRepository<Adjunto, Long> {
    Optional<Adjunto> findByTicketIdAndTipo(Long ticketId, String tipo);
    void deleteByTicketId(Long ticketId);
}
