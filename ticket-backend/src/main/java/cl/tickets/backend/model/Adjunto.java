package cl.tickets.backend.model;

import jakarta.persistence.*;

/** Imagen o documento de un ticket. Se guarda aparte para no cargar los archivos al listar tickets. */
@Entity
@Table(name = "adjuntos", uniqueConstraints = @UniqueConstraint(columnNames = {"ticketId", "tipo"}))
public class Adjunto {
    public static final String IMAGEN = "IMAGEN";
    public static final String DOCUMENTO = "DOCUMENTO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long ticketId;

    @Column(nullable = false)
    private String tipo; // IMAGEN o DOCUMENTO

    private String nombre;
    private String contentType;

    @Column(columnDefinition = "bytea", nullable = false)
    private byte[] datos;

    public Long getId() { return id; }
    public Long getTicketId() { return ticketId; }
    public void setTicketId(Long ticketId) { this.ticketId = ticketId; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public byte[] getDatos() { return datos; }
    public void setDatos(byte[] datos) { this.datos = datos; }
}
