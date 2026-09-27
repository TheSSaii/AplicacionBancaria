package com.sistemabancario02.banco02.service;

import com.sistemabancario02.banco02.entity.*;
import com.sistemabancario02.banco02.repository.SolicitudCuentaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class SolicitudCuentaService {

    private final SolicitudCuentaRepository solicitudCuentaRepository;
    private final CuentaService cuentaService;

    public SolicitudCuenta crearSolicitud(Cliente cliente, TipoCuenta tipoCuenta) {
        SolicitudCuenta solicitud = SolicitudCuenta.builder()
                .cliente(cliente)
                .tipoCuenta(tipoCuenta)
                .estado(EstadoSolicitud.PENDIENTE)
                .fechaSolicitud(LocalDateTime.now())
                .build();
        return solicitudCuentaRepository.save(solicitud);
    }

    public List<SolicitudCuenta> obtenerSolicitudesPendientes() {
        return solicitudCuentaRepository.findByEstado(EstadoSolicitud.PENDIENTE);
    }

    public List<SolicitudCuenta> obtenerPorCliente(Cliente cliente) {
        return solicitudCuentaRepository.findByClienteOrderByFechaSolicitudDesc(cliente);
    }

    @Transactional
    public Cuenta aprobarSolicitud(Long solicitudId) {
        SolicitudCuenta solicitud = solicitudCuentaRepository.findById(solicitudId)
                .orElseThrow(() -> new RuntimeException("Solicitud no encontrada con ID: " + solicitudId));

        if (solicitud.getEstado() != EstadoSolicitud.PENDIENTE) {
            throw new RuntimeException("La solicitud ya ha sido procesada previamente.");
        }

        // Generar número de cuenta aleatorio de 10 dígitos único
        String numeroCuentaGenerado = generarNumeroCuentaUnico();

        Cuenta nuevaCuenta = cuentaService.crearCuenta(
                solicitud.getCliente(),
                numeroCuentaGenerado,
                solicitud.getTipoCuenta(),
                0.0
        );

        solicitud.setEstado(EstadoSolicitud.APROBADA);
        solicitud.setFechaRespuesta(LocalDateTime.now());
        solicitudCuentaRepository.save(solicitud);

        return nuevaCuenta;
    }

    @Transactional
    public void rechazarSolicitud(Long solicitudId) {
        SolicitudCuenta solicitud = solicitudCuentaRepository.findById(solicitudId)
                .orElseThrow(() -> new RuntimeException("Solicitud no encontrada con ID: " + solicitudId));

        if (solicitud.getEstado() != EstadoSolicitud.PENDIENTE) {
            throw new RuntimeException("La solicitud ya ha sido procesada previamente.");
        }

        solicitud.setEstado(EstadoSolicitud.RECHAZADA);
        solicitud.setFechaRespuesta(LocalDateTime.now());
        solicitudCuentaRepository.save(solicitud);
    }

    private String generarNumeroCuentaUnico() {
        Random random = new Random();
        String numero;
        do {
            long randomNum = 1000000000L + (long)(random.nextDouble() * 8999999999L);
            numero = String.valueOf(randomNum);
        } while (cuentaService.buscarPorNumero(numero).isPresent());
        return numero;
    }
}
