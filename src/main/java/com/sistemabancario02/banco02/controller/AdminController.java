package com.sistemabancario02.banco02.controller;

import com.sistemabancario02.banco02.entity.Cliente;
import com.sistemabancario02.banco02.entity.Cuenta;
import com.sistemabancario02.banco02.entity.TipoCuenta;
import com.sistemabancario02.banco02.repository.AdministradorRepository;
import com.sistemabancario02.banco02.service.*;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.ui.Model;
import lombok.RequiredArgsConstructor;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final ClienteService clienteService;
    private final CuentaService cuentaService;
    private final AdministradorRepository administradorRepository;
    private final com.sistemabancario02.banco02.service.SolicitudCuentaService solicitudCuentaService;
    private final MovimientoService movimientoService;

    @GetMapping("/login")
    public String mostrarLogin(HttpSession session) {
        if (session.getAttribute("admin") != null) {
            return "redirect:/admin/";
        }
        return "redirect:/";
    }

    @PostMapping("/login")
    public String login(@RequestParam String username,
                        @RequestParam String password,
                        HttpSession session,
                        RedirectAttributes redirectAttributes) {
        var adminOpt = administradorRepository.findByUsername(username);
        if (adminOpt.isPresent() && adminOpt.get().getPassword().equals(password)) {
            session.setAttribute("admin", adminOpt.get().getUsername());
            session.setAttribute("adminNombre", adminOpt.get().getNombre());
            return "redirect:/admin/";
        }
        redirectAttributes.addFlashAttribute("error", "Usuario o contraseña de administrador incorrectos.");
        return "redirect:/";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session, RedirectAttributes redirectAttributes) {
        session.removeAttribute("admin");
        session.removeAttribute("adminNombre");
        redirectAttributes.addFlashAttribute("mensaje", "Sesión administrativa cerrada correctamente.");
        return "redirect:/";
    }

    /**
     * Muestra la página principal del panel de administración
     */
    @GetMapping({"", "/"})
    public String adminHome(Model model) {
        return "admin/index";
    }

    @GetMapping("/index")
    public String index(Model model) {
        return "admin/index";
    }


    /**
     * Muestra el formulario para crear un nuevo cliente
     */
    @GetMapping("/crear-cliente")
    public String mostrarFormularioCrearCliente(Model model) {
        model.addAttribute("cliente", new Cliente());
        return "admin/crear-cliente";
    }

    /**
     * Procesa la creación de un nuevo cliente
     */
    @PostMapping("/crear-cliente")
    public String crearCliente(@ModelAttribute Cliente cliente, RedirectAttributes redirectAttributes) {
        try {
            clienteService.crearCliente(cliente);
            redirectAttributes.addFlashAttribute("mensaje", "Cliente creado exitosamente");
            redirectAttributes.addFlashAttribute("error", false);
            return "redirect:/admin/";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("mensaje", "Error al crear cliente: " + e.getMessage());
            redirectAttributes.addFlashAttribute("error", true);
            return "redirect:/admin/crear-cliente";
        }
    }

    /**
     * Muestra el formulario para crear una nueva cuenta
     */
    @GetMapping("/crear-cuenta")
    public String mostrarFormularioCrearCuenta(Model model) {
        model.addAttribute("tiposCuenta", TipoCuenta.values());
        return "admin/crear-cuenta";
    }

    /**
     * Procesa la creación de una nueva cuenta
     */
    @PostMapping("/crear-cuenta")
    public String crearCuenta(@RequestParam String identificacionCliente,
                             @RequestParam String numeroCuenta,
                             @RequestParam TipoCuenta tipoCuenta,
                             @RequestParam double saldo,
                             RedirectAttributes redirectAttributes) {
        try {
            Cliente cliente = clienteService.buscarPorIdentificacionCliente(identificacionCliente)
                    .orElseThrow(() -> new RuntimeException("Cliente no encontrado"));

            cuentaService.crearCuenta(cliente, numeroCuenta, tipoCuenta, saldo);
            redirectAttributes.addFlashAttribute("mensaje", "Cuenta creada exitosamente");
            redirectAttributes.addFlashAttribute("error", false);
            return "redirect:/admin/";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("mensaje", "Error al crear cuenta: " + e.getMessage());
            redirectAttributes.addFlashAttribute("error", true);
            return "redirect:/admin/crear-cuenta";
        }
    }

    /**
     * Muestra la base de datos de clientes y sus cuentas
     */
    @GetMapping("/clientes")
    public String verClientes(Model model) {
        model.addAttribute("clientes", clienteService.obtenerTodosLosClientes());
        return "admin/clientes";
    }

    /**
     * Muestra las solicitudes de apertura de cuenta pendientes
     */
    @GetMapping("/solicitudes")
    public String verSolicitudes(Model model) {
        model.addAttribute("solicitudes", solicitudCuentaService.obtenerSolicitudesPendientes());
        return "admin/solicitudes";
    }

    /**
     * Aprueba una solicitud de apertura de cuenta y genera la cuenta bancaria
     */
    @PostMapping("/solicitudes/aprobar")
    public String aprobarSolicitud(@RequestParam Long solicitudId, RedirectAttributes redirectAttributes) {
        try {
            var cuentaGenerada = solicitudCuentaService.aprobarSolicitud(solicitudId);
            redirectAttributes.addFlashAttribute("mensaje", "Solicitud aprobada con éxito. Se ha generado la cuenta N° " + cuentaGenerada.getNumeroCuenta());
            redirectAttributes.addFlashAttribute("error", false);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("mensaje", "Error al aprobar solicitud: " + e.getMessage());
            redirectAttributes.addFlashAttribute("error", true);
        }
        return "redirect:/admin/solicitudes";
    }

    /**
     * Rechaza una solicitud de apertura de cuenta
     */
    @PostMapping("/solicitudes/rechazar")
    public String rechazarSolicitud(@RequestParam Long solicitudId, RedirectAttributes redirectAttributes) {
        try {
            solicitudCuentaService.rechazarSolicitud(solicitudId);
            redirectAttributes.addFlashAttribute("mensaje", "Solicitud rechazada correctamente.");
            redirectAttributes.addFlashAttribute("error", false);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("mensaje", "Error al rechazar solicitud: " + e.getMessage());
            redirectAttributes.addFlashAttribute("error", true);
        }
        return "redirect:/admin/solicitudes";
    }

    /**
     * Bloquea un cliente desde el panel admin
     */
    @PostMapping("/clientes/bloquear")
    public String bloquearClienteAdmin(@RequestParam String identificacionCliente, RedirectAttributes redirectAttributes) {
        try {
            clienteService.bloquearClientePorAdmin(identificacionCliente);
            redirectAttributes.addFlashAttribute("mensaje", "Cliente con ID " + identificacionCliente + " ha sido bloqueado exitosamente.");
            redirectAttributes.addFlashAttribute("error", false);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("mensaje", "Error al bloquear cliente: " + e.getMessage());
            redirectAttributes.addFlashAttribute("error", true);
        }
        return "redirect:/admin/clientes";
    }

    /**
     * Desbloquea un cliente desde el panel admin
     */
    @PostMapping("/clientes/desbloquear")
    public String desbloquearClienteAdmin(@RequestParam String identificacionCliente, RedirectAttributes redirectAttributes) {
        try {
            clienteService.desbloquearClientePorAdmin(identificacionCliente);
            redirectAttributes.addFlashAttribute("mensaje", "Cliente con ID " + identificacionCliente + " ha sido desbloqueado exitosamente.");
            redirectAttributes.addFlashAttribute("error", false);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("mensaje", "Error al desbloquear cliente: " + e.getMessage());
            redirectAttributes.addFlashAttribute("error", true);
        }
        return "redirect:/admin/clientes";
    }

    /**
     * Bloquea una cuenta bancaria desde el panel admin
     */
    @PostMapping("/cuentas/bloquear")
    public String bloquearCuentaAdmin(@RequestParam String numeroCuenta, RedirectAttributes redirectAttributes) {
        try {
            cuentaService.bloquearCuenta(numeroCuenta);
            redirectAttributes.addFlashAttribute("mensaje", "Cuenta N° " + numeroCuenta + " ha sido bloqueada exitosamente.");
            redirectAttributes.addFlashAttribute("error", false);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("mensaje", "Error al bloquear cuenta: " + e.getMessage());
            redirectAttributes.addFlashAttribute("error", true);
        }
        return "redirect:/admin/clientes";
    }

    /**
     * Desbloquea una cuenta bancaria desde el panel admin
     */
    @PostMapping("/cuentas/desbloquear")
    public String desbloquearCuentaAdmin(@RequestParam String numeroCuenta, RedirectAttributes redirectAttributes) {
        try {
            cuentaService.desbloquearCuenta(numeroCuenta);
            redirectAttributes.addFlashAttribute("mensaje", "Cuenta N° " + numeroCuenta + " ha sido desbloqueada exitosamente.");
            redirectAttributes.addFlashAttribute("error", false);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("mensaje", "Error al desbloquear cuenta: " + e.getMessage());
            redirectAttributes.addFlashAttribute("error", true);
        }
        return "redirect:/admin/clientes";
    }

    /**
     * Muestra el formulario para desbloquear un cliente con cambio de PIN
     */
    @GetMapping("/desbloquear")
    public String mostrarFormularioDesbloqueo(Model model) {
        return "admin/desbloquear";
    }

    /**
     * Procesa el desbloqueo de un cliente asignándole nuevo PIN
     */
    @PostMapping("/desbloquear")
    public String desbloquear(@RequestParam String identificacionCliente,
                             @RequestParam String nuevoPin,
                             RedirectAttributes redirectAttributes) {
        try {
            Cliente cliente = clienteService.buscarPorIdentificacionCliente(identificacionCliente)
                    .orElseThrow(() -> new RuntimeException("Cliente no encontrado"));

            if (!cliente.isBloqueado()) {
                throw new RuntimeException("El cliente no está bloqueado");
            }

            clienteService.desbloquearCliente(identificacionCliente, nuevoPin);
            redirectAttributes.addFlashAttribute("mensaje", "Cliente desbloqueado exitosamente");
            redirectAttributes.addFlashAttribute("error", false);
            return "redirect:/admin/";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("mensaje", "Error al desbloquear cliente: " + e.getMessage());
            redirectAttributes.addFlashAttribute("error", true);
            return "redirect:/admin/desbloquear";
        }
    }

    @GetMapping("/cuentas/{numeroCuenta}/movimientos")
    public String verMovimientos(@PathVariable String numeroCuenta, Model model) {
        var cuenta = cuentaService.buscarPorNumero(numeroCuenta)
                .orElseThrow(() -> new RuntimeException("Cuenta no encontrada"));
        var movimientos = movimientoService.buscarPorCuenta(numeroCuenta);
        model.addAttribute("cuenta", cuenta);
        model.addAttribute("movimientos", movimientos);
        return "admin/movimientos";
    }
    

    /**
     * Redirige a la página de inicio del admin cuando se accede a la ruta base
     */
    @GetMapping("")
    public String redirectToHome() {
        return "redirect:/admin/";
    }
}