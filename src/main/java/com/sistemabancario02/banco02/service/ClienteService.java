package com.sistemabancario02.banco02.service;

import java.util.Optional;
import org.springframework.stereotype.Service;
import com.sistemabancario02.banco02.entity.*;
import com.sistemabancario02.banco02.repository.*;
import java.util.List;
import lombok.*;

@Service
@RequiredArgsConstructor
public class ClienteService{

    private final ClienteRepository clienteRepository;

    public Cliente crearCliente(Cliente cliente) {
        if (cliente.getIdentificacionCliente() == null || cliente.getIdentificacionCliente().trim().isEmpty()) {
            throw new RuntimeException("La identificación del cliente no puede estar vacía.");
        }
        if (clienteRepository.findByIdentificacionCliente(cliente.getIdentificacionCliente()).isPresent()) {
            throw new RuntimeException("Ya existe un cliente registrado con la identificación: " + cliente.getIdentificacionCliente());
        }
        if (cliente.getPin() == null || !cliente.getPin().matches("\\d{4}")) {
            throw new RuntimeException("El PIN debe tener exactamente 4 dígitos numéricos.");
        }

        cliente.setNombre(cliente.getNombre() != null ? cliente.getNombre().toUpperCase().trim() : "");
        cliente.setBloqueado(false);
        cliente.setIntentosFallidos(0);
        return clienteRepository.save(cliente);
    }

    public List<Cliente> obtenerTodosLosClientes() {
        return clienteRepository.findAll();
    }


    //Metodo con retorno de datos opcional que busca clientes por identificación
    public Optional<Cliente> buscarPorIdentificacionCliente(String identificacionCliente){
        return clienteRepository.findByIdentificacionCliente(identificacionCliente);
    }

    //Metodo para validar el pin del cliente con el cual puede acceder a los productos
    public boolean validarPin(Cliente cliente, String pin){
        //Devuelve false en caso de que el cliente al que se quiere acceder esta bloqueado
        if(cliente.isBloqueado()) return false;
        //Se compara el pin ingresado por el usuario con el pin real del usuario establecido en la DB
        //Si el pin es correcto no se agregan intentos fallidos y se guarda
        if(cliente.getPin().equals(pin)){
            cliente.setIntentosFallidos(0);
            //Se almacena la informacion almacenada hasta el momento a cerca de los intentos fallidos, ya sea que el pin fue valido o no 
            clienteRepository.save(cliente);
            return true;
        }else{
            //si se da el else a la condición anterior, se le sumara al valor actual del intentos fallidos un +1 y se volveran a almacenar en memoria.
            int intentos = cliente.getIntentosFallidos() + 1;
            cliente.setIntentosFallidos(intentos);
            /*
            * en esta condicion se evalua la cantidad de intentos fallidos, si es mayor a 3
            * se bloquea al cliente
            * */
            if(intentos >= 3){
                cliente.setBloqueado(true);
            }
            /*
            * Se Almacena los datos y valores cambiados
            * */
            clienteRepository.save(cliente);
            return false;

        }
        
    }

    //Metodo para bloquear un cliente por medio del admin
    public void bloquearClientePorAdmin(String identificacionCliente) {
        Cliente cliente = buscarPorIdentificacionCliente(identificacionCliente)
            .orElseThrow(() -> new RuntimeException("Cliente no encontrado"));
        cliente.setBloqueado(true);
    clienteRepository.save(cliente);
}
    //Metodo para desbloquear Un cliente bloqueado
    public void desbloquearClientePorAdmin(String identificacionCliente) {
        Cliente cliente = buscarPorIdentificacionCliente(identificacionCliente)
            .orElseThrow(() -> new RuntimeException("Cliente no encontrado"));
        cliente.setBloqueado(false);
        cliente.setIntentosFallidos(0);
        clienteRepository.save(cliente);
    }

    //Metodo para desbloquear un cliente y asignarle nuevo PIN (utilizado en el formulario existente de admin)
    public void desbloquearCliente(String identificacionCliente, String nuevoPin) {
        if (nuevoPin == null || !nuevoPin.matches("\\d{4}")) {
            throw new RuntimeException("El nuevo PIN debe tener exactamente 4 dígitos numéricos.");
        }
        desbloquearClientePorAdmin(identificacionCliente);
        Cliente cliente = buscarPorIdentificacionCliente(identificacionCliente).get();
        cliente.setPin(nuevoPin);
        clienteRepository.save(cliente);
    }


    //Metodo para cambiar el pin y guardar el nuevo valor
    public void cambiarPin(Cliente cliente, String nuevoPin){
        if (nuevoPin == null || !nuevoPin.matches("\\d{4}")) {
            throw new RuntimeException("La nueva clave debe tener exactamente 4 digitos numericos.");
        }
        if (nuevoPin.equals(cliente.getPin())) {
            throw new RuntimeException("La nueva clave debe ser diferente a la actual.");
        }
        cliente.setPin(nuevoPin);
        clienteRepository.save(cliente);
    }

    //Metodo para incrementar intentos y guardar el valor
    public void incrementarIntento(Cliente cliente){
        cliente.setIntentosFallidos(cliente.getIntentosFallidos() + 1);
        clienteRepository.save(cliente);
    }

    //Metodo para Reiniciar la cantidad de intentos actuales y guardarlos
    public void reiniciarIntentos(Cliente cliente){
        cliente.setIntentosFallidos(0);
        clienteRepository.save(cliente);
    }

    //Metodo para Bloquear Cliente
    public void bloquearCliente(Cliente cliente){
        cliente.setBloqueado(true);
        clienteRepository.save(cliente);
    }


}
