package cl.tickets.backend.model;

import jakarta.persistence.*;

@Entity
@Table(name = "tickets")
public class Ticket {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long usuarioId;

    @Column(nullable = false)
    private String autor;

    @Column(nullable = false)
    private String titulo;

    @Column(nullable = false, length = 2000)
    private String descripcion;

    private String ubicacion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Prioridad prioridad = Prioridad.MEDIA;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Estado estado = Estado.NO_SOLUCIONADO;

    private boolean tieneImagen;
    private boolean tieneDocumento;
    private String documentoNombre;
    private String documentoTipo;

    @Column(nullable = false)
    private long fechaCreacion;

    @Column(nullable = false)
    private long fechaActualizacion;

    @Column(length = 2000)
    private String respuesta;

    private Long fechaRespuesta;

    private boolean respuestaLeida = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }
    public String getAutor() { return autor; }
    public void setAutor(String autor) { this.autor = autor; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getUbicacion() { return ubicacion; }
    public void setUbicacion(String ubicacion) { this.ubicacion = ubicacion; }
    public Prioridad getPrioridad() { return prioridad; }
    public void setPrioridad(Prioridad prioridad) { this.prioridad = prioridad; }
    public Estado getEstado() { return estado; }
    public void setEstado(Estado estado) { this.estado = estado; }
    public boolean isTieneImagen() { return tieneImagen; }
    public void setTieneImagen(boolean tieneImagen) { this.tieneImagen = tieneImagen; }
    public boolean isTieneDocumento() { return tieneDocumento; }
    public void setTieneDocumento(boolean tieneDocumento) { this.tieneDocumento = tieneDocumento; }
    public String getDocumentoNombre() { return documentoNombre; }
    public void setDocumentoNombre(String documentoNombre) { this.documentoNombre = documentoNombre; }
    public String getDocumentoTipo() { return documentoTipo; }
    public void setDocumentoTipo(String documentoTipo) { this.documentoTipo = documentoTipo; }
    public long getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(long fechaCreacion) { this.fechaCreacion = fechaCreacion; }
    public long getFechaActualizacion() { return fechaActualizacion; }
    public void setFechaActualizacion(long fechaActualizacion) { this.fechaActualizacion = fechaActualizacion; }
    public String getRespuesta() { return respuesta; }
    public void setRespuesta(String respuesta) { this.respuesta = respuesta; }
    public Long getFechaRespuesta() { return fechaRespuesta; }
    public void setFechaRespuesta(Long fechaRespuesta) { this.fechaRespuesta = fechaRespuesta; }
    public boolean isRespuestaLeida() { return respuestaLeida; }
    public void setRespuestaLeida(boolean respuestaLeida) { this.respuestaLeida = respuestaLeida; }
}
