package cl.tickets.backend.service;

import cl.tickets.backend.dto.GestionRequest;
import cl.tickets.backend.dto.RespuestaRequest;
import cl.tickets.backend.dto.TicketRequest;
import cl.tickets.backend.dto.TicketResponse;
import cl.tickets.backend.model.Adjunto;
import cl.tickets.backend.model.Estado;
import cl.tickets.backend.model.Ticket;
import cl.tickets.backend.repository.AdjuntoRepository;
import cl.tickets.backend.repository.TicketRepository;
import cl.tickets.backend.security.UsuarioAutenticado;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Set;

@Service
public class TicketService {
    static final long MAX_ADJUNTO_BYTES = 8L * 1024 * 1024;
    static final Set<String> TIPOS_DOCUMENTO = Set.of(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document");

    private final TicketRepository tickets;
    private final AdjuntoRepository adjuntos;

    public TicketService(TicketRepository tickets, AdjuntoRepository adjuntos) {
        this.tickets = tickets;
        this.adjuntos = adjuntos;
    }

    /** El administrador ve todos los tickets; el usuario solo los suyos. */
    @Transactional(readOnly = true)
    public List<TicketResponse> listar(UsuarioAutenticado usuario) {
        List<Ticket> lista = usuario.esAdmin()
                ? tickets.findAllByOrderByFechaCreacionDesc()
                : tickets.findByUsuarioIdOrderByFechaCreacionDesc(usuario.id());
        return lista.stream().map(TicketResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public TicketResponse obtener(Long id, UsuarioAutenticado usuario) {
        return TicketResponse.de(conAcceso(id, usuario));
    }

    @Transactional
    public TicketResponse crear(TicketRequest peticion, UsuarioAutenticado usuario) {
        long ahora = System.currentTimeMillis();
        Ticket t = new Ticket();
        t.setUsuarioId(usuario.id());
        t.setAutor(usuario.nombre());
        t.setTitulo(peticion.titulo().trim());
        t.setDescripcion(peticion.descripcion().trim());
        t.setUbicacion(peticion.ubicacion() == null ? "" : peticion.ubicacion().trim());
        t.setPrioridad(peticion.prioridad());
        t.setEstado(Estado.NO_SOLUCIONADO);
        t.setFechaCreacion(ahora);
        t.setFechaActualizacion(ahora);
        return TicketResponse.de(tickets.save(t));
    }

    /** Solo ADMIN (lo exige la configuración de seguridad): cambia estado y/o prioridad. */
    @Transactional
    public TicketResponse gestionar(Long id, GestionRequest peticion) {
        Ticket t = buscar(id);
        if (peticion.estado() != null) t.setEstado(peticion.estado());
        if (peticion.prioridad() != null) t.setPrioridad(peticion.prioridad());
        t.setFechaActualizacion(System.currentTimeMillis());
        return TicketResponse.de(tickets.save(t));
    }

    /** Solo ADMIN: deja una respuesta para el usuario (queda como "no leída"). */
    @Transactional
    public TicketResponse responder(Long id, RespuestaRequest peticion) {
        Ticket t = buscar(id);
        long ahora = System.currentTimeMillis();
        t.setRespuesta(peticion.texto().trim());
        t.setFechaRespuesta(ahora);
        t.setRespuestaLeida(false);
        t.setFechaActualizacion(ahora);
        return TicketResponse.de(tickets.save(t));
    }

    /** El dueño del ticket marca la respuesta como leída. */
    @Transactional
    public TicketResponse marcarLeida(Long id, UsuarioAutenticado usuario) {
        Ticket t = conAcceso(id, usuario);
        if (t.getUsuarioId().equals(usuario.id()) && !t.isRespuestaLeida()) {
            t.setRespuestaLeida(true);
            t = tickets.save(t);
        }
        return TicketResponse.de(t);
    }

    @Transactional
    public TicketResponse guardarAdjunto(Long id, String tipo, MultipartFile archivo, UsuarioAutenticado usuario)
            throws IOException {
        Ticket t = conAcceso(id, usuario);
        validarArchivo(tipo, archivo);

        Adjunto adjunto = adjuntos.findByTicketIdAndTipo(id, tipo).orElseGet(Adjunto::new);
        adjunto.setTicketId(id);
        adjunto.setTipo(tipo);
        adjunto.setNombre(archivo.getOriginalFilename());
        adjunto.setContentType(archivo.getContentType());
        adjunto.setDatos(archivo.getBytes());
        adjuntos.save(adjunto);

        if (Adjunto.IMAGEN.equals(tipo)) {
            t.setTieneImagen(true);
        } else {
            t.setTieneDocumento(true);
            t.setDocumentoNombre(archivo.getOriginalFilename());
            t.setDocumentoTipo(archivo.getContentType());
        }
        t.setFechaActualizacion(System.currentTimeMillis());
        return TicketResponse.de(tickets.save(t));
    }

    @Transactional(readOnly = true)
    public Adjunto obtenerAdjunto(Long id, String tipo, UsuarioAutenticado usuario) {
        conAcceso(id, usuario);
        return adjuntos.findByTicketIdAndTipo(id, tipo)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "El ticket no tiene ese archivo"));
    }

    @Transactional
    public void eliminar(Long id, UsuarioAutenticado usuario) {
        Ticket t = conAcceso(id, usuario);
        adjuntos.deleteByTicketId(id);
        tickets.delete(t);
    }

    private void validarArchivo(String tipo, MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "El archivo está vacío");
        }
        if (archivo.getSize() > MAX_ADJUNTO_BYTES) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "El archivo supera el máximo de 8 MB");
        }
        String contentType = archivo.getContentType() == null ? "" : archivo.getContentType();
        if (Adjunto.IMAGEN.equals(tipo) && !contentType.startsWith("image/")) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "El archivo debe ser una imagen");
        }
        if (Adjunto.DOCUMENTO.equals(tipo) && !TIPOS_DOCUMENTO.contains(contentType)) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "El documento debe ser PDF o Word");
        }
    }

    private Ticket buscar(Long id) {
        return tickets.findById(id)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "Ticket no encontrado"));
    }

    private Ticket conAcceso(Long id, UsuarioAutenticado usuario) {
        Ticket t = buscar(id);
        if (!usuario.esAdmin() && !t.getUsuarioId().equals(usuario.id())) {
            throw new ErrorNegocio(HttpStatus.FORBIDDEN, "No tienes acceso a este ticket");
        }
        return t;
    }
}
