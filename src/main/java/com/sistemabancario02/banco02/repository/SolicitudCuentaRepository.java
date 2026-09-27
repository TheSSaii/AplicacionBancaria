package com.sistemabancario02.banco02.repository;

import com.sistemabancario02.banco02.entity.Cliente;
import com.sistemabancario02.banco02.entity.EstadoSolicitud;
import com.sistemabancario02.banco02.entity.SolicitudCuenta;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SolicitudCuentaRepository extends JpaRepository<SolicitudCuenta, Long> {
    List<SolicitudCuenta> findByEstado(EstadoSolicitud estado);
    List<SolicitudCuenta> findByClienteOrderByFechaSolicitudDesc(Cliente cliente);
}
