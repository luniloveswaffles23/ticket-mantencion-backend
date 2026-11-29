package cl.tickets.backend.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Prueba de punta a punta: seguridad JWT, roles, tickets y archivos contra una base H2 en memoria. */
@SpringBootTest
@AutoConfigureMockMvc
class TicketApiIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;

    private String registrar(String nombre, String correo) throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"" + nombre + "\",\"correo\":\"" + correo + "\",\"clave\":\"secreta1\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        return json.readTree(r.getResponse().getContentAsString()).get("token").asText();
    }

    private String correoUnico(String base) {
        return base + System.nanoTime() + "@duocuc.cl";
    }

    private long crearTicket(String token) throws Exception {
        MvcResult r = mvc.perform(post("/api/tickets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Cables dañados\",\"descripcion\":\"Hay cables expuestos en el pasillo\","
                                + "\"ubicacion\":\"Sala 5\",\"prioridad\":\"URGENTE\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("NO_SOLUCIONADO"))
                .andReturn();
        return json.readTree(r.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void sinTokenLaApiResponde401() throws Exception {
        mvc.perform(get("/api/tickets")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/tickets").header("Authorization", "Bearer invalido"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void saludEsPublico() throws Exception {
        mvc.perform(get("/api/salud")).andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("ok"));
    }

    @Test
    void registroValidaDatosYRechazaCorreosRepetidos() throws Exception {
        String correo = correoUnico("repetido");
        registrar("Luna", correo);

        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Luna\",\"correo\":\"" + correo + "\",\"clave\":\"secreta1\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe una cuenta con ese correo"));

        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Lu\",\"correo\":\"no-es-correo\",\"clave\":\"123\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginConClaveMalaDa401() throws Exception {
        String correo = correoUnico("login");
        registrar("Luna", correo);

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + correo + "\",\"clave\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Correo o contraseña incorrectos"));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + correo + "\",\"clave\":\"secreta1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.rol").value("USUARIO"));
    }

    @Test
    void ticketInvalidoDa400ConMensaje() throws Exception {
        String token = registrar("Luna", correoUnico("invalido"));

        mvc.perform(post("/api/tickets").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"ab\",\"descripcion\":\"corta\",\"prioridad\":\"ALTA\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
    }

    @Test
    void flujoCompletoUsuarioYAdministrador() throws Exception {
        String token = registrar("Luna", correoUnico("luna"));
        String otroToken = registrar("Otra", correoUnico("otra"));
        long id = crearTicket(token);

        // El usuario ve su ticket; otro usuario no puede verlo
        mvc.perform(get("/api/tickets").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/tickets/" + id).header("Authorization", "Bearer " + otroToken))
                .andExpect(status().isForbidden());

        // Un usuario común no puede gestionar ni responder
        mvc.perform(patch("/api/tickets/" + id + "/gestion").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"SOLUCIONADO\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/tickets/" + id + "/respuesta").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"texto\":\"Lo arreglé yo\"}"))
                .andExpect(status().isForbidden());

        // El administrador (correo configurado) ve todo, cambia el estado y responde
        String admin = registrar("Admin", "admin@colegio.cl");
        mvc.perform(patch("/api/tickets/" + id + "/gestion").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"EN_PROCESO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_PROCESO"));
        mvc.perform(post("/api/tickets/" + id + "/respuesta").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"texto\":\"Un técnico va en camino\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.respuestaLeida").value(false));

        // El usuario ve la respuesta y la marca como leída
        mvc.perform(get("/api/tickets/" + id).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.respuesta").value("Un técnico va en camino"))
                .andExpect(jsonPath("$.estado").value("EN_PROCESO"));
        mvc.perform(post("/api/tickets/" + id + "/leida").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.respuestaLeida").value(true));
    }

    @Test
    void subirYDescargarImagenYDocumento() throws Exception {
        String token = registrar("Luna", correoUnico("archivos"));
        long id = crearTicket(token);
        byte[] bytes = {1, 2, 3, 4, 5};

        mvc.perform(multipart(HttpMethod.PUT, "/api/tickets/" + id + "/imagen")
                        .file(new MockMultipartFile("archivo", "foto.jpg", "image/jpeg", bytes))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tieneImagen").value(true));

        mvc.perform(multipart(HttpMethod.PUT, "/api/tickets/" + id + "/documento")
                        .file(new MockMultipartFile("archivo", "informe.pdf", "application/pdf", bytes))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tieneDocumento").value(true))
                .andExpect(jsonPath("$.documentoNombre").value("informe.pdf"));

        MvcResult descarga = mvc.perform(get("/api/tickets/" + id + "/imagen")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("image/jpeg"))
                .andReturn();
        assertArrayEquals(bytes, descarga.getResponse().getContentAsByteArray());

        // Un archivo que no es imagen se rechaza
        mvc.perform(multipart(HttpMethod.PUT, "/api/tickets/" + id + "/imagen")
                        .file(new MockMultipartFile("archivo", "a.txt", "text/plain", bytes))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void eliminarTicket() throws Exception {
        String token = registrar("Luna", correoUnico("borrar"));
        long id = crearTicket(token);

        mvc.perform(delete("/api/tickets/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/tickets/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());

        MvcResult lista = mvc.perform(get("/api/tickets").header("Authorization", "Bearer " + token)).andReturn();
        JsonNode tickets = json.readTree(lista.getResponse().getContentAsString());
        assertEquals(0, tickets.size());
        assertTrue(tickets.isArray());
        assertFalse(tickets.elements().hasNext());
    }
}
