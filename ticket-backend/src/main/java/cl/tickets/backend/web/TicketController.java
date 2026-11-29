package cl.tickets.backend.web;

import cl.tickets.backend.dto.GestionRequest;
import cl.tickets.backend.dto.RespuestaRequest;
import cl.tickets.backend.dto.TicketRequest;
import cl.tickets.backend.dto.TicketResponse;
import cl.tickets.backend.model.Adjunto;
import cl.tickets.backend.security.UsuarioAutenticado;
import cl.tickets.backend.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {
    private final TicketService service;

    public TicketController(TicketService service) {
        this.service = service;
    }

    @GetMapping
    public List<TicketResponse> listar(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.listar(usuario);
    }

    @GetMapping("/{id}")
    public TicketResponse obtener(@PathVariable Long id, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.obtener(id, usuario);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketResponse crear(@Valid @RequestBody TicketRequest peticion,
                                @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.crear(peticion, usuario);
    }

    @PatchMapping("/{id}/gestion")
    public TicketResponse gestionar(@PathVariable Long id, @RequestBody GestionRequest peticion) {
        return service.gestionar(id, peticion);
    }

    @PostMapping("/{id}/respuesta")
    public TicketResponse responder(@PathVariable Long id, @Valid @RequestBody RespuestaRequest peticion) {
        return service.responder(id, peticion);
    }

    @PostMapping("/{id}/leida")
    public TicketResponse marcarLeida(@PathVariable Long id, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.marcarLeida(id, usuario);
    }

    @PutMapping(value = "/{id}/imagen", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public TicketResponse subirImagen(@PathVariable Long id, @RequestParam("archivo") MultipartFile archivo,
                                      @AuthenticationPrincipal UsuarioAutenticado usuario) throws IOException {
        return service.guardarAdjunto(id, Adjunto.IMAGEN, archivo, usuario);
    }

    @PutMapping(value = "/{id}/documento", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public TicketResponse subirDocumento(@PathVariable Long id, @RequestParam("archivo") MultipartFile archivo,
                                         @AuthenticationPrincipal UsuarioAutenticado usuario) throws IOException {
        return service.guardarAdjunto(id, Adjunto.DOCUMENTO, archivo, usuario);
    }

    @GetMapping("/{id}/imagen")
    public ResponseEntity<byte[]> imagen(@PathVariable Long id, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return archivo(service.obtenerAdjunto(id, Adjunto.IMAGEN, usuario));
    }

    @GetMapping("/{id}/documento")
    public ResponseEntity<byte[]> documento(@PathVariable Long id, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return archivo(service.obtenerAdjunto(id, Adjunto.DOCUMENTO, usuario));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        service.eliminar(id, usuario);
    }

    private ResponseEntity<byte[]> archivo(Adjunto adjunto) {
        String tipo = adjunto.getContentType() == null ? MediaType.APPLICATION_OCTET_STREAM_VALUE : adjunto.getContentType();
        String nombre = adjunto.getNombre() == null ? "archivo" : adjunto.getNombre();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(tipo))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(nombre, StandardCharsets.UTF_8).build().toString())
                .body(adjunto.getDatos());
    }
}
