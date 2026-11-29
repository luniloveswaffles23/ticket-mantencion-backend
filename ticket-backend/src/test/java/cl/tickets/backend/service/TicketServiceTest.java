package cl.tickets.backend.service;

import cl.tickets.backend.dto.GestionRequest;
import cl.tickets.backend.dto.RespuestaRequest;
import cl.tickets.backend.dto.TicketRequest;
import cl.tickets.backend.dto.TicketResponse;
import cl.tickets.backend.model.Adjunto;
import cl.tickets.backend.model.Estado;
import cl.tickets.backend.model.Prioridad;
import cl.tickets.backend.model.Ticket;
import cl.tickets.backend.repository.AdjuntoRepository;
import cl.tickets.backend.repository.TicketRepository;
import cl.tickets.backend.security.UsuarioAutenticado;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository tickets;
    @Mock
    private AdjuntoRepository adjuntos;
    @InjectMocks
    private TicketService servicio;

    private final UsuarioAutenticado luna = new UsuarioAutenticado(1L, "Luna", "luna@duocuc.cl", "USUARIO");
    private final UsuarioAutenticado otro = new UsuarioAutenticado(2L, "Otro", "otro@duocuc.cl", "USUARIO");
    private final UsuarioAutenticado admin = new UsuarioAutenticado(9L, "Admin", "admin@colegio.cl", "ADMIN");

    private Ticket ticketDeLuna() {
        Ticket t = new Ticket();
        t.setId(10L);
        t.setUsuarioId(1L);
        t.setAutor("Luna");
        t.setTitulo("Cables dañados");
        t.setDescripcion("Cables expuestos en el pasillo");
        t.setFechaCreacion(1L);
        t.setFechaActualizacion(1L);
        return t;
    }

    @Test
    void crear_empiezaComoNoSolucionadoYGuardaAlAutor() {
        when(tickets.save(any(Ticket.class))).thenAnswer(inv -> {
            Ticket t = inv.getArgument(0);
            t.setId(5L);
            return t;
        });

        TicketResponse r = servicio.crear(
                new TicketRequest(" Corte de luz ", "No hay luz en el segundo piso", " Sala 5 ", Prioridad.ALTA), luna);

        assertEquals(Estado.NO_SOLUCIONADO, r.estado());
        assertEquals(Prioridad.ALTA, r.prioridad());
        assertEquals("Corte de luz", r.titulo());
        assertEquals("Sala 5", r.ubicacion());
        assertEquals(1L, r.usuarioId());
        assertEquals("Luna", r.autor());
        assertFalse(r.tieneImagen());
    }

    @Test
    void listar_usuarioVeSoloLosSuyosYAdminVeTodos() {
        when(tickets.findByUsuarioIdOrderByFechaCreacionDesc(1L)).thenReturn(List.of(ticketDeLuna()));
        when(tickets.findAllByOrderByFechaCreacionDesc()).thenReturn(List.of(ticketDeLuna(), ticketDeLuna()));

        assertEquals(1, servicio.listar(luna).size());
        assertEquals(2, servicio.listar(admin).size());
        verify(tickets, never()).findByUsuarioIdOrderByFechaCreacionDesc(9L);
    }

    @Test
    void obtener_deOtroUsuarioDa403PeroElAdminPuede() {
        when(tickets.findById(10L)).thenReturn(Optional.of(ticketDeLuna()));

        ErrorNegocio e = assertThrows(ErrorNegocio.class, () -> servicio.obtener(10L, otro));

        assertEquals(HttpStatus.FORBIDDEN, e.getEstado());
        assertEquals(10L, servicio.obtener(10L, admin).id());
        assertEquals(10L, servicio.obtener(10L, luna).id());
    }

    @Test
    void obtener_inexistenteDa404() {
        when(tickets.findById(99L)).thenReturn(Optional.empty());

        ErrorNegocio e = assertThrows(ErrorNegocio.class, () -> servicio.obtener(99L, admin));

        assertEquals(HttpStatus.NOT_FOUND, e.getEstado());
    }

    @Test
    void gestionar_cambiaSoloLoQueSeEnvia() {
        when(tickets.findById(10L)).thenReturn(Optional.of(ticketDeLuna()));
        when(tickets.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        TicketResponse r = servicio.gestionar(10L, new GestionRequest(Estado.EN_PROCESO, null));

        assertEquals(Estado.EN_PROCESO, r.estado());
        assertEquals(Prioridad.MEDIA, r.prioridad());
        assertTrue(r.fechaActualizacion() > 1L);
    }

    @Test
    void responder_guardaElTextoYLoMarcaComoNoLeido() {
        when(tickets.findById(10L)).thenReturn(Optional.of(ticketDeLuna()));
        when(tickets.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        TicketResponse r = servicio.responder(10L, new RespuestaRequest(" Ya enviamos a un técnico "));

        assertEquals("Ya enviamos a un técnico", r.respuesta());
        assertFalse(r.respuestaLeida());
        assertNotNull(r.fechaRespuesta());
    }

    @Test
    void marcarLeida_soloLoHaceElDueno() {
        Ticket t = ticketDeLuna();
        t.setRespuestaLeida(false);
        when(tickets.findById(10L)).thenReturn(Optional.of(t));
        when(tickets.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        // El admin ve el ticket pero no cambia el estado de lectura del dueño
        assertFalse(servicio.marcarLeida(10L, admin).respuestaLeida());
        assertTrue(servicio.marcarLeida(10L, luna).respuestaLeida());
    }

    @Test
    void guardarImagen_marcaElTicketYGuardaElArchivo() throws IOException {
        when(tickets.findById(10L)).thenReturn(Optional.of(ticketDeLuna()));
        when(adjuntos.findByTicketIdAndTipo(10L, Adjunto.IMAGEN)).thenReturn(Optional.empty());
        when(tickets.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));
        MockMultipartFile foto = new MockMultipartFile("archivo", "foto.jpg", "image/jpeg", new byte[]{1, 2, 3});

        TicketResponse r = servicio.guardarAdjunto(10L, Adjunto.IMAGEN, foto, luna);

        assertTrue(r.tieneImagen());
        verify(adjuntos).save(any(Adjunto.class));
    }

    @Test
    void guardarDocumento_aceptaPdfYGuardaSuNombre() throws IOException {
        when(tickets.findById(10L)).thenReturn(Optional.of(ticketDeLuna()));
        when(adjuntos.findByTicketIdAndTipo(10L, Adjunto.DOCUMENTO)).thenReturn(Optional.empty());
        when(tickets.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));
        MockMultipartFile pdf = new MockMultipartFile("archivo", "informe.pdf", "application/pdf", new byte[]{1});

        TicketResponse r = servicio.guardarAdjunto(10L, Adjunto.DOCUMENTO, pdf, luna);

        assertTrue(r.tieneDocumento());
        assertEquals("informe.pdf", r.documentoNombre());
    }

    @Test
    void guardarAdjunto_conTipoInvalidoDa400() {
        when(tickets.findById(10L)).thenReturn(Optional.of(ticketDeLuna()));
        MockMultipartFile texto = new MockMultipartFile("archivo", "a.txt", "text/plain", new byte[]{1});
        MockMultipartFile vacio = new MockMultipartFile("archivo", "foto.jpg", "image/jpeg", new byte[0]);

        ErrorNegocio comoImagen = assertThrows(ErrorNegocio.class,
                () -> servicio.guardarAdjunto(10L, Adjunto.IMAGEN, texto, luna));
        ErrorNegocio comoDocumento = assertThrows(ErrorNegocio.class,
                () -> servicio.guardarAdjunto(10L, Adjunto.DOCUMENTO, texto, luna));
        ErrorNegocio archivoVacio = assertThrows(ErrorNegocio.class,
                () -> servicio.guardarAdjunto(10L, Adjunto.IMAGEN, vacio, luna));

        assertEquals(HttpStatus.BAD_REQUEST, comoImagen.getEstado());
        assertEquals(HttpStatus.BAD_REQUEST, comoDocumento.getEstado());
        assertEquals(HttpStatus.BAD_REQUEST, archivoVacio.getEstado());
        verifyNoInteractions(adjuntos);
    }

    @Test
    void eliminar_borraAdjuntosYTicketSoloSiHayAcceso() {
        when(tickets.findById(10L)).thenReturn(Optional.of(ticketDeLuna()));

        assertThrows(ErrorNegocio.class, () -> servicio.eliminar(10L, otro));
        verify(tickets, never()).delete(any(Ticket.class));

        servicio.eliminar(10L, luna);

        verify(adjuntos).deleteByTicketId(10L);
        verify(tickets).delete(any(Ticket.class));
    }
}
