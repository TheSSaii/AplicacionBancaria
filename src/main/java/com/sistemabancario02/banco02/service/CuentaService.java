package com.sistemabancario02.banco02.service;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.sistemabancario02.banco02.repository.*;
import com.sistemabancario02.banco02.entity.*;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CuentaService {
     private final CuentaRepository cuentaRepository;

     //Metodo para crear cuentas que son accedidas por medio del Repositorio de dicha clase
     public Cuenta crearCuenta( Cliente cliente, String numeroCuenta, TipoCuenta tipoCuenta, double saldo){
         Cuenta cuenta = Cuenta.builder()
                 .cliente(cliente)
                 .numeroCuenta(numeroCuenta)
                 .bloqueada(false)
                 .tipoCuenta(tipoCuenta)
                 .saldo(saldo)
                 .build();
         return cuentaRepository.save(cuenta);
     }


    //Se define opcional el buscar una cuenta por numeroCuenta de cuenta
    public Optional<Cuenta> buscarPorNumero(String numeroCuenta){
        return cuentaRepository.findByNumeroCuenta(numeroCuenta);
    }

    //Se consulta el saldo de Cuenta por medio del getter saldo
    public double consultarSaldo(Cuenta cuenta){
        return cuenta.getSaldo();
    }

    //Metodo actualizar saldo con metodo Setter para el saldo a la instancia cuenta y se guarda el cambio
    public void actualizarSaldo(Cuenta cuenta, double nuevoSaldo) {
        cuenta.setSaldo(nuevoSaldo);
        cuentaRepository.save(cuenta);
    }

    //Se accede a la lista de cuentas y se busca por clientes con el repositorio de cuenta
    public List<Cuenta> buscarPorCliente(Cliente cliente) {
        return cuentaRepository.findByCliente(cliente);
    }

    // Metodo para bloquear una cuenta bancaria
    public void bloquearCuenta(String numeroCuenta) {
        Cuenta cuenta = buscarPorNumero(numeroCuenta)
                .orElseThrow(() -> new RuntimeException("Cuenta no encontrada con número: " + numeroCuenta));
        cuenta.setBloqueada(true);
        cuentaRepository.save(cuenta);
    }

    // Metodo para desbloquear una cuenta bancaria
    public void desbloquearCuenta(String numeroCuenta) {
        Cuenta cuenta = buscarPorNumero(numeroCuenta)
                .orElseThrow(() -> new RuntimeException("Cuenta no encontrada con número: " + numeroCuenta));
        cuenta.setBloqueada(false);
        cuentaRepository.save(cuenta);
    }

    // Metodo para obtener todas las cuentas existentes (uso del admin)
    public List<Cuenta> obtenerTodasLasCuentas() {
        return cuentaRepository.findAll();
    }
}
