package com.example.demo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.repo.appUserRepo;
import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApiIntegrationTests {

    static final String PRODUCTO = "{\"nombre\":\"Cafe\",\"descripcion\":\"Molido\",\"lote\":\"A1\",\"precioUnitario\":10,\"fechaCaducidad\":\"2030-01-01\"}";
    static final String CATEGORIA = "{\"nombre\":\"Bebidas\"}";
    static final String COMENTARIO = "{\"username\":\"ana\",\"comentario_corto\":\"Bueno\",\"estrellas\":5}";
    static final String IMAGEN = "{\"url\":\"http://localhost/a.png\",\"prioridad\":1}";

    @Autowired
    MockMvc mvc;

    @Autowired
    appUserRepo users;

    MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, String token, String body) {
        return json(request, body).header("Authorization", "Bearer " + token);
    }

    String account() throws Exception {
        String username = UUID.randomUUID().toString();
        String body = "{\"username\":\"" + username + "\",\"password\":\"" + UUID.randomUUID() + "\",\"role\":\"ADMIN\"}";
        mvc.perform(json(post("/auth/register"), body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("USER"));
        return body;
    }

    String read(MockHttpServletRequestBuilder request, String path) throws Exception {
        return JsonPath.read(mvc.perform(request).andReturn().getResponse().getContentAsString(), path);
    }

    String login(String body) throws Exception {
        return read(json(post("/auth/login"), body), "$.accessToken");
    }

    String admin() throws Exception {
        String body = account();
        users.findByUsername(JsonPath.read(body, "$.username")).orElseThrow().setRole("ADMIN");
        return login(body);
    }

    @Test
    void getEndpointsArePublic() throws Exception {
        for (String path : new String[] { "/productos", "/categorias", "/comentarios", "/imagenes" }) {
            mvc.perform(get(path)).andExpect(status().isOk());
        }
        for (String path : new String[] { "/producto/x", "/categoria/x", "/categoria/producto/x",
                "/comentario/x", "/comentarios/x", "/imagen/x", "/imagenes/producto/x" }) {
            mvc.perform(get(path)).andExpect(status().isNotFound());
        }
    }

    @Test
    void writeWithoutTokenIsUnauthorized() throws Exception {
        mvc.perform(json(post("/producto"), PRODUCTO)).andExpect(status().isUnauthorized());
    }

    @Test
    void userCannotWriteProductsOrCategories() throws Exception {
        String token = login(account());
        mvc.perform(auth(post("/producto"), token, PRODUCTO)).andExpect(status().isForbidden());
        mvc.perform(auth(post("/categoria"), token, CATEGORIA)).andExpect(status().isForbidden());
    }

    @Test
    void userAndAdminCanWriteCommentsAndImages() throws Exception {
        for (String token : new String[] { login(account()), admin() }) {
            mvc.perform(auth(post("/comentario"), token, COMENTARIO)).andExpect(status().isCreated());
            mvc.perform(auth(post("/imagen"), token, IMAGEN)).andExpect(status().isCreated());
        }
    }

    @Test
    void wrongPasswordIsUnauthorized() throws Exception {
        String username = JsonPath.read(account(), "$.username");
        String body = "{\"username\":\"" + username + "\",\"password\":\"" + UUID.randomUUID() + "\"}";
        mvc.perform(json(post("/auth/login"), body)).andExpect(status().isUnauthorized());
    }

    @Test
    void invalidDtoIsBadRequest() throws Exception {
        mvc.perform(json(post("/auth/register"), "{}")).andExpect(status().isBadRequest());
        mvc.perform(auth(post("/comentario"), login(account()), "{}")).andExpect(status().isBadRequest());
    }

    @Test
    void patchChangesOnlySentFields() throws Exception {
        String token = admin();
        String id = read(auth(post("/producto"), token, PRODUCTO), "$.id");
        mvc.perform(auth(patch("/producto/" + id), token, "{\"nombre\":\"Te\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Te"))
                .andExpect(jsonPath("$.lote").value("A1"));
    }

    @Test
    void openApiPublishesBearerScheme() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }
}
