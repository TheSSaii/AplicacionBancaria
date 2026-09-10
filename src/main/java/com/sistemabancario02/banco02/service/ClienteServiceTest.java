package com.sistemabancario02.banco02.service;

import com.sistemabancario02.banco02.entity.*;
import com.sistemabancario02.banco02.repository.*;
import com.sistemabancario02.banco02.service.*;
import com.sistemabancario02.banco02.controller.*;
import com.sistemabancario02.banco02.dto.*;

import org.juni
import org.mockito.junit.jupiter.api.MockitoExtension.*;
import org.mockito.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
public class ClienteServiceTest {

    @injectMocks
    private ClienteService clienteService;

    @Test
    void testCreateCliente() {
        // Arrange
        ClienteDTO clienteDTO = new ClienteDTO();
        clienteDTO.setNome("João");
        clienteDTO.setCpf("12345678900");
        clienteDTO.setEmail("joao@email.com");

        // Act
        Cliente result = clienteService.createCliente(clienteDTO);

        // Assert
        Assertions.assertNotNull(result);
        Assertions.assertEquals("João", result.getNome());
    }

    @Test
    void testGetClienteById() {
        // Arrange
        Long clienteId = 1L;

        // Act
        Cliente result = clienteService.getClienteById(clienteId);

        // Assert
        Assertions.assertNotNull(result);
        Assertions.assertEquals(clienteId, result.getId());
    }
}