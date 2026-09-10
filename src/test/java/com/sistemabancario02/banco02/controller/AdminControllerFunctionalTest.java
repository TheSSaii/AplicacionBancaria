package com.sistemabancario02.banco02.controller;

import com.sistemabancario02.banco02.entity.Cliente;
import com.sistemabancario02.banco02.entity.TipoCuenta;
import com.sistemabancario02.banco02.repository.ClienteRepository;
import com.sistemabancario02.banco02.repository.CuentaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminControllerFunctionalTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private CuentaRepository cuentaRepository;

    @Test
    @DisplayName("GET /admin/ debe cargar la vista del panel admin con status 200")
    void testAdminIndex() throws Exception {
        mockMvc.perform(get("/admin/"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/index"));
    }

    @Test
    @DisplayName("GET /admin/crear-cliente debe mostrar formulario")
    void testMostrarCrearCliente() throws Exception {
        mockMvc.perform(get("/admin/crear-cliente"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/crear-cliente"))
                .andExpect(model().attributeExists("cliente"));
    }

    @Test
    @DisplayName("POST /admin/crear-cliente debe registrar cliente y redirigir a /admin/")
    void testCrearClienteExitoso() throws Exception {
        mockMvc.perform(post("/admin/crear-cliente")
                        .param("nombre", "CARLOS ANDRES")
                        .param("identificacionCliente", "99887766")
                        .param("pin", "4321"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/"))
                .andExpect(flash().attribute("mensaje", "Cliente creado exitosamente"));

        assertTrue(clienteRepository.findByIdentificacionCliente("99887766").isPresent());
    }

    @Test
    @DisplayName("POST /admin/crear-cuenta debe registrar cuenta asociada al cliente")
    void testCrearCuentaExitoso() throws Exception {
        Cliente cliente = clienteRepository.save(Cliente.builder()
                .nombre("ANA GOMEZ")
                .identificacionCliente("55443322")
                .pin("1111")
                .bloqueado(false)
                .intentosFallidos(0)
                .build());

        mockMvc.perform(post("/admin/crear-cuenta")
                        .param("identificacionCliente", "55443322")
                        .param("numeroCuenta", "CTA-5544")
                        .param("tipoCuenta", TipoCuenta.AHORROS.name())
                        .param("saldo", "300000.0"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/"))
                .andExpect(flash().attribute("mensaje", "Cuenta creada exitosamente"));

        assertTrue(cuentaRepository.findByNumeroCuenta("CTA-5544").isPresent());
    }

    @Test
    @DisplayName("POST /admin/desbloquear debe restablecer un cliente bloqueado con nuevo PIN")
    void testDesbloquearCliente() throws Exception {
        Cliente bloqueado = clienteRepository.save(Cliente.builder()
                .nombre("MARIA LOPEZ")
                .identificacionCliente("77889900")
                .pin("0000")
                .bloqueado(true)
                .intentosFallidos(3)
                .build());

        mockMvc.perform(post("/admin/desbloquear")
                        .param("identificacionCliente", "77889900")
                        .param("nuevoPin", "5678"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/"))
                .andExpect(flash().attribute("mensaje", "Cliente desbloqueado exitosamente"));

        Cliente desbloqueado = clienteRepository.findByIdentificacionCliente("77889900").orElseThrow();
        org.junit.jupiter.api.Assertions.assertFalse(desbloqueado.isBloqueado());
        assertEquals("5678", desbloqueado.getPin());
    }

    private void assertEquals(String expected, String actual) {
        org.junit.jupiter.api.Assertions.assertEquals(expected, actual);
    }
}
