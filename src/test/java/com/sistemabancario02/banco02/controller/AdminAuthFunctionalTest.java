package com.sistemabancario02.banco02.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.equalTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AdminAuthFunctionalTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("GET /admin/login debe cargar la vista de login administrativo con status 200")
    void testMostrarLoginAdmin() throws Exception {
        mockMvc.perform(get("/admin/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/login"));
    }

    @Test
    @DisplayName("POST /admin/login con credenciales incorrectas debe mostrar mensaje de error")
    void testLoginAdminCredencialesInvalidas() throws Exception {
        mockMvc.perform(post("/admin/login")
                        .param("username", "admin")
                        .param("password", "clave_incorrecta"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/login"))
                .andExpect(flash().attribute("error", "Usuario o contraseña de administrador incorrectos."));
    }

    @Test
    @DisplayName("POST /admin/login con credenciales correctas debe crear sesion y redirigir a /admin/")
    void testLoginAdminExitoso() throws Exception {
        mockMvc.perform(post("/admin/login")
                        .param("username", "admin")
                        .param("password", "admin123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/"))
                .andExpect(request().sessionAttribute("admin", equalTo("admin")));
    }

    @Test
    @DisplayName("GET /admin/login si ya tiene sesion activa debe redirigir a /admin/")
    void testLoginAdminYaAutenticadoRedirigeAIndex() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("admin", "admin");

        mockMvc.perform(get("/admin/login").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/"));
    }

    @Test
    @DisplayName("GET /admin/logout debe remover sesion y redirigir a /admin/login")
    void testLogoutAdmin() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("admin", "admin");

        mockMvc.perform(get("/admin/logout").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/login"))
                .andExpect(flash().attributeExists("mensaje"));
    }
}
