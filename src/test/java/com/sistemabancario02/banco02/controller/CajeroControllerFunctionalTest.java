package com.sistemabancario02.banco02.controller;

import com.sistemabancario02.banco02.entity.Cliente;
import com.sistemabancario02.banco02.entity.Cuenta;
import com.sistemabancario02.banco02.entity.TipoCuenta;
import com.sistemabancario02.banco02.repository.ClienteRepository;
import com.sistemabancario02.banco02.repository.CuentaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CajeroControllerFunctionalTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private CuentaRepository cuentaRepository;

    private Cliente clienteTest;
    private Cuenta cuentaTest;

    @BeforeEach
    void setUp() {
        clienteTest = Cliente.builder()
                .nombre("JUAN PEREZ")
                .identificacionCliente("11223344")
                .pin("1234")
                .bloqueado(false)
                .intentosFallidos(0)
                .build();
        clienteTest = clienteRepository.save(clienteTest);

        cuentaTest = Cuenta.builder()
                .numeroCuenta("CUENTA-100")
                .identificacionCliente("11223344")
                .saldo(500000.0)
                .tipoCuenta(TipoCuenta.AHORROS)
                .cliente(clienteTest)
                .build();
        cuentaTest = cuentaRepository.save(cuentaTest);
    }

    @Test
    @DisplayName("GET /cajero/login debe cargar la vista de login con status 200")
    void testMostrarLogin() throws Exception {
        mockMvc.perform(get("/cajero/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("cajero/login"));
    }

    @Test
    @DisplayName("POST /cajero/login con cuenta inexistente debe redirigir con mensaje de error")
    void testLoginCuentaInexistente() throws Exception {
        mockMvc.perform(post("/cajero/login")
                        .param("numeroCuenta", "999999")
                        .param("pin", "1234"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cajero/login"))
                .andExpect(flash().attribute("error", "Cuenta no encontrada."));
    }

    @Test
    @DisplayName("POST /cajero/login con PIN incorrecto debe aumentar intentos y mostrar error")
    void testLoginPinIncorrecto() throws Exception {
        mockMvc.perform(post("/cajero/login")
                        .param("numeroCuenta", "CUENTA-100")
                        .param("pin", "0000"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cajero/login"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    @DisplayName("POST /cajero/login con credenciales correctas debe autenticar y redirigir a /cajero/menu")
    void testLoginExitoso() throws Exception {
        mockMvc.perform(post("/cajero/login")
                        .param("numeroCuenta", "CUENTA-100")
                        .param("pin", "1234"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cajero/menu"))
                .andExpect(request().sessionAttribute("cliente", org.hamcrest.Matchers.notNullValue()));
    }

    @Test
    @DisplayName("GET /cajero/menu sin sesión debe redirigir a /cajero/login")
    void testMenuSinSesion() throws Exception {
        mockMvc.perform(get("/cajero/menu"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cajero/login"));
    }

    @Test
    @DisplayName("GET /cajero/menu con sesión activa debe cargar la vista de menú con datos del cliente")
    void testMenuConSesion() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("cliente", clienteTest);

        mockMvc.perform(get("/cajero/menu").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("cajero/menu"))
                .andExpect(model().attributeExists("cliente"))
                .andExpect(model().attributeExists("cuentas"));
    }

    @Test
    @DisplayName("POST /cajero/consignar debe abonar saldo correctamente a la cuenta")
    void testConsignarDinero() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("cliente", clienteTest);

        mockMvc.perform(post("/cajero/consignar")
                        .session(session)
                        .param("numeroCuenta", "CUENTA-100")
                        .param("monto", "50000.0"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cajero/menu"))
                .andExpect(flash().attributeExists("mensaje"));

        Cuenta actualizada = cuentaRepository.findByNumeroCuenta("CUENTA-100").orElseThrow();
        assertEquals(550000.0, actualizada.getSaldo());
    }

    @Test
    @DisplayName("POST /cajero/retiro debe debitar saldo correctamente de la cuenta")
    void testRetirarDinero() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("cliente", clienteTest);

        mockMvc.perform(post("/cajero/retiro")
                        .session(session)
                        .param("identificacionCliente", "11223344")
                        .param("numeroCuenta", "CUENTA-100")
                        .param("monto", "100000.0"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cajero/menu"))
                .andExpect(flash().attribute("mensaje", "Retiro exitoso."));

        Cuenta actualizada = cuentaRepository.findByNumeroCuenta("CUENTA-100").orElseThrow();
        assertEquals(400000.0, actualizada.getSaldo());
    }

    @Test
    @DisplayName("GET /cajero/logout debe invalidar la sesión y redirigir al login")
    void testLogout() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("cliente", clienteTest);

        mockMvc.perform(get("/cajero/logout").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cajero/login"));
    }
}
