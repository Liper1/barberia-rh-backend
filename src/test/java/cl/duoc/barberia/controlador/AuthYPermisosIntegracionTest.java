package cl.duoc.barberia.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pruebas de integracion de autenticacion y permisos: levantan la aplicacion completa
 * con H2 en memoria y los datos de prueba, y hacen peticiones HTTP simuladas (MockMvc).
 * Cada prueba se deshace al terminar (@Transactional).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthYPermisosIntegracionTest {

    private static final String PRODUCTO_NUEVO = """
            {"codigo": "SER-900", "nombre": "Corte infantil", "categoria": "Cortes",
             "descripcion": "Corte para niños", "duracion": 30, "precio": 4000, "precioOferta": null,
             "stock": 10, "stockCritico": 2, "imagen": "/img/servicios/corte.jpg"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    // ---------- login ----------

    @Test
    void loginCorrectoEntregaTokensYUsuarioSinClave() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\": \"admin@duoc.cl\", \"clave\": \"admin123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken", notNullValue()))
                .andExpect(jsonPath("$.refreshToken", notNullValue()))
                .andExpect(jsonPath("$.tipoToken", is("Bearer")))
                .andExpect(jsonPath("$.usuario.tipo", is("Administrador")))
                .andExpect(jsonPath("$.usuario.clave").doesNotExist());
    }

    @Test
    void loginAceptaCorreoConMayusculasYEspacios() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\": \"  Admin@DUOC.cl \", \"clave\": \"admin123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.correo", is("admin@duoc.cl")));
    }

    @Test
    void loginConClaveIncorrectaDa401() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\": \"admin@duoc.cl\", \"clave\": \"otra\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.estado", is(401)))
                .andExpect(jsonPath("$.mensaje", is("Correo o contraseña incorrectos.")));
    }

    // ---------- 401 y rutas publicas ----------

    @Test
    void catalogoEsPublico() throws Exception {
        mockMvc.perform(get("/api/v1/productos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(7)))
                .andExpect(jsonPath("$[0].categoria", is("Cortes")));
        mockMvc.perform(get("/api/v1/categorias")).andExpect(status().isOk());
    }

    @Test
    void sinTokenDa401ConJson() throws Exception {
        mockMvc.perform(get("/api/v1/boletas"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.estado", is(401)))
                .andExpect(jsonPath("$.ruta", is("/api/v1/boletas")));
    }

    @Test
    void tokenFalsoDa401() throws Exception {
        mockMvc.perform(get("/api/v1/auth/yo").header("Authorization", "Bearer esto.no.sirve"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje", is("Token inválido o expirado.")));
    }

    // ---------- permisos por rol ----------

    @Test
    void vendedorNoPuedeCrearProducto() throws Exception {
        String token = login("vendedor@duoc.cl", "vende123").get("accessToken").asText();
        mockMvc.perform(post("/api/v1/productos").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(PRODUCTO_NUEVO))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.estado", is(403)));
    }

    @Test
    void vendedorPuedeLeerBoletas() throws Exception {
        String token = login("vendedor@duoc.cl", "vende123").get("accessToken").asText();
        mockMvc.perform(get("/api/v1/boletas").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void adminPuedeCrearProducto() throws Exception {
        String token = login("admin@duoc.cl", "admin123").get("accessToken").asText();
        mockMvc.perform(post("/api/v1/productos").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(PRODUCTO_NUEVO))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.codigo", is("SER-900")))
                .andExpect(jsonPath("$.categoria", is("Cortes")));
    }

    @Test
    void editarProductoConVersionViejaDa409() throws Exception {
        String token = login("admin@duoc.cl", "admin123").get("accessToken").asText();
        JsonNode producto = objectMapper.readTree(mockMvc.perform(get("/api/v1/productos/2"))
                .andReturn().getResponse().getContentAsString());
        long version = producto.get("version").asLong();
        String cuerpo = """
                {"codigo": "SER-002", "nombre": "Corte degradado", "categoria": "Cortes", "descripcion": "Editado",
                 "duracion": 45, "precio": 7000, "precioOferta": null, "stock": 30, "stockCritico": 6,
                 "imagen": "/img/servicios/degradado.jpg", "version": %d}
                """;

        // Primera edicion con la version vigente: OK y la version sube
        mockMvc.perform(put("/api/v1/productos/2").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo.formatted(version)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version", is((int) version + 1)));

        // Segunda edicion con la version que ya no es la vigente: 409
        mockMvc.perform(put("/api/v1/productos/2").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo.formatted(version)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje", is("El servicio fue modificado por otra persona. Recarga y vuelve a intentar.")));
    }

    @Test
    void productoConDatosInvalidosDa400ConErroresPorCampo() throws Exception {
        String token = login("admin@duoc.cl", "admin123").get("accessToken").asText();
        mockMvc.perform(post("/api/v1/productos").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"codigo\": \"\", \"precio\": -5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.codigo", notNullValue()))
                .andExpect(jsonPath("$.errores.precio", notNullValue()));
    }

    @Test
    void noSePuedeBorrarCategoriaConProductos() throws Exception {
        String token = login("admin@duoc.cl", "admin123").get("accessToken").asText();
        mockMvc.perform(delete("/api/v1/categorias/1").header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());
    }

    @Test
    void clienteSoloVeSusBoletasYNoLasDeOtro() throws Exception {
        JsonNode sesion = login("cliente@gmail.com", "cliente1");
        String token = sesion.get("accessToken").asText();
        int idCliente = sesion.get("usuario").get("id").asInt();

        mockMvc.perform(get("/api/v1/boletas").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[*].usuarioId", everyItem(is(idCliente))));

        // La boleta 10002 es de Javiera: el cliente recibe 403
        long idBoletaAjena = buscarIdBoletaPorNumero(10002);
        mockMvc.perform(get("/api/v1/boletas/" + idBoletaAjena).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void clienteCompraYBajaElStock() throws Exception {
        String token = login("cliente@gmail.com", "cliente1").get("accessToken").asText();
        String compra = """
                {"cliente": {"nombre": "Matías", "apellidos": "González Rojas", "correo": "cliente@gmail.com",
                             "region": "Valparaíso", "comuna": "Viña del Mar", "calle": "Calle 5 Norte 220"},
                 "items": [{"productoId": 1, "cantidad": 2}],
                 "tarjeta": "4111111111111111"}
                """;
        String respuesta = mockMvc.perform(post("/api/v1/boletas").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(compra))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado", is("Pagada")))
                .andExpect(jsonPath("$.total", is(10000)))
                .andReturn().getResponse().getContentAsString();
        JsonNode boleta = objectMapper.readTree(respuesta);
        assertEquals(10000 + boleta.get("id").asInt(), boleta.get("numero").asInt());

        mockMvc.perform(get("/api/v1/productos/1"))
                .andExpect(jsonPath("$.stock", is(38)));
    }

    @Test
    void cantidadMayorA99Da400() throws Exception {
        String token = login("cliente@gmail.com", "cliente1").get("accessToken").asText();
        mockMvc.perform(post("/api/v1/boletas").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(compraCon("[{\"productoId\": 1, \"cantidad\": 100}]")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores['items[0].cantidad']", notNullValue()));
    }

    @Test
    void cantidadesGigantesDelMismoProductoDan400() throws Exception {
        String token = login("cliente@gmail.com", "cliente1").get("accessToken").asText();
        String items = "[{\"productoId\": 1, \"cantidad\": 2147483647}, {\"productoId\": 1, \"cantidad\": 2147483647}]";
        mockMvc.perform(post("/api/v1/boletas").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(compraCon(items)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/productos/1")).andExpect(jsonPath("$.stock", is(40)));
    }

    @Test
    void sumaDeItemsSobre99Da400() throws Exception {
        String token = login("cliente@gmail.com", "cliente1").get("accessToken").asText();
        String items = "[{\"productoId\": 1, \"cantidad\": 60}, {\"productoId\": 1, \"cantidad\": 40}]";
        mockMvc.perform(post("/api/v1/boletas").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(compraCon(items)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.items", is("Se pueden comprar hasta 99 unidades de cada servicio.")));
    }

    // ---------- refresh ----------

    @Test
    void refreshEntregaUnAccessTokenNuevoQueFunciona() throws Exception {
        String refresh = login("cliente@gmail.com", "cliente1").get("refreshToken").asText();

        String respuesta = mockMvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"" + refresh + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken", notNullValue()))
                .andReturn().getResponse().getContentAsString();
        String nuevoAccess = objectMapper.readTree(respuesta).get("accessToken").asText();

        mockMvc.perform(get("/api/v1/auth/yo").header("Authorization", "Bearer " + nuevoAccess))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo", is("cliente@gmail.com")));
    }

    @Test
    void refreshTokenNoSirveComoAccessToken() throws Exception {
        String refresh = login("admin@duoc.cl", "admin123").get("refreshToken").asText();
        mockMvc.perform(get("/api/v1/auth/yo").header("Authorization", "Bearer " + refresh))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void accessTokenNoSirveComoRefreshToken() throws Exception {
        String access = login("admin@duoc.cl", "admin123").get("accessToken").asText();
        mockMvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"" + access + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje", is("El token no es de tipo refresh.")));
    }

    @Test
    void refreshRotaYElAnteriorDejaDeServir() throws Exception {
        String refresh = login("cliente@gmail.com", "cliente1").get("refreshToken").asText();

        JsonNode nuevo = objectMapper.readTree(refrescar(refresh)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        String refreshNuevo = nuevo.get("refreshToken").asText();
        assertNotEquals(refresh, refreshNuevo, "la rotacion debe entregar otro refresh token");

        refrescar(refresh)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje", is("La sesión ya no es válida. Inicia sesión de nuevo.")));
        refrescar(refreshNuevo).andExpect(status().isOk());
    }

    @Test
    void logoutInvalidaElRefreshToken() throws Exception {
        JsonNode sesion = login("cliente@gmail.com", "cliente1");

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + sesion.get("accessToken").asText()))
                .andExpect(status().isNoContent());

        refrescar(sesion.get("refreshToken").asText()).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutSinTokenDa401() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout")).andExpect(status().isUnauthorized());
    }

    @Test
    void cambiarLaClaveInvalidaElRefreshAnterior() throws Exception {
        JsonNode sesion = login("cliente@gmail.com", "cliente1");
        long id = sesion.get("usuario").get("id").asLong();
        String perfil = """
                {"run": "111111111", "nombre": "Matías", "apellidos": "González Rojas", "correo": "cliente@gmail.com",
                 "clave": "nueva1", "region": "Valparaíso", "comuna": "Viña del Mar", "direccion": "Calle 5 Norte 220"}
                """;
        mockMvc.perform(put("/api/v1/usuarios/" + id)
                        .header("Authorization", "Bearer " + sesion.get("accessToken").asText())
                        .contentType(MediaType.APPLICATION_JSON).content(perfil))
                .andExpect(status().isOk());

        refrescar(sesion.get("refreshToken").asText()).andExpect(status().isUnauthorized());
        login("cliente@gmail.com", "nueva1");
    }

    // ---------- registro ----------

    @Test
    void registroConRunInvalidoDa400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content(registro("123456789", "nuevo@gmail.com")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.run", notNullValue()));
    }

    @Test
    void registroConCorreoRepetidoDa409() throws Exception {
        mockMvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content(registro("200000005", "cliente@gmail.com")))
                .andExpect(status().isConflict());
    }

    @Test
    void registroValidoCreaClienteQuePuedeEntrar() throws Exception {
        mockMvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content(registro("200000005", "nuevo@gmail.com")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo", is("Cliente")))
                .andExpect(jsonPath("$.clave").doesNotExist());
        login("nuevo@gmail.com", "clave1");
    }

    // ---------- ayudas ----------

    private JsonNode login(String correo, String clave) throws Exception {
        String respuesta = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\": \"" + correo + "\", \"clave\": \"" + clave + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta);
    }

    private String compraCon(String items) {
        return """
                {"cliente": {"nombre": "Matías", "apellidos": "González Rojas", "correo": "cliente@gmail.com",
                             "region": "Valparaíso", "comuna": "Viña del Mar", "calle": "Calle 5 Norte 220"},
                 "items": %s, "tarjeta": "4111111111111111"}
                """.formatted(items);
    }

    private ResultActions refrescar(String refreshToken) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\": \"" + refreshToken + "\"}"));
    }

    private long buscarIdBoletaPorNumero(int numero) throws Exception {
        String token = login("admin@duoc.cl", "admin123").get("accessToken").asText();
        String respuesta = mockMvc.perform(get("/api/v1/boletas").header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getContentAsString();
        for (JsonNode boleta : objectMapper.readTree(respuesta)) {
            if (boleta.get("numero").asInt() == numero) {
                return boleta.get("id").asLong();
            }
        }
        throw new IllegalStateException("No se encontró la boleta " + numero);
    }

    private String registro(String run, String correo) {
        return """
                {"run": "%s", "nombre": "Nuevo", "apellidos": "Cliente Prueba", "correo": "%s",
                 "clave": "clave1", "region": "Región Metropolitana", "comuna": "Santiago", "direccion": "Calle 123"}
                """.formatted(run, correo);
    }
}
