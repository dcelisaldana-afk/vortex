package com.vortex.controller;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.vortex.config.SesionUsuario;
import com.vortex.dao.RolDao;
import com.vortex.dao.UsuarioDao;
import com.vortex.entity.Rol;
import com.vortex.entity.Usuario;
import com.vortex.service.AuditoriaService;
import com.vortex.service.CorreoService;
import com.vortex.service.PasswordService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

/**
 * HU-01 iniciar y cerrar sesion  |  HU-02 registro de clientes con correo de bienvenida.
 *  GET  /login      formulario       POST /login     valida correo y contraseña
 *  GET  /logout     cierra sesion
 *  GET  /registro   formulario       POST /registro  crea un Cliente y envia el correo
 */
@Controller
public class AuthController {

    private static final String ERROR_LOGIN = "Correo o contraseña incorrectos";

    private final UsuarioDao usuarioDao;
    private final RolDao rolDao;
    private final PasswordService passwordService;
    private final CorreoService correoService;
    private final AuditoriaService auditoria;

    public AuthController(UsuarioDao usuarioDao, RolDao rolDao, PasswordService passwordService,
                          CorreoService correoService, AuditoriaService auditoria) {
        this.auditoria = auditoria;
        this.usuarioDao = usuarioDao;
        this.rolDao = rolDao;
        this.passwordService = passwordService;
        this.correoService = correoService;
    }

    @GetMapping("/login")
    public String login(@RequestParam(required = false) String volver, HttpSession sesion, Model model) {
        if (sesion.getAttribute(SesionUsuario.ATRIBUTO) != null) {
            return "redirect:/panel";
        }
        model.addAttribute("volver", volver);
        return "auth/login";
    }

    @PostMapping("/login")
    public String entrar(@RequestParam String correo, @RequestParam String password,
                         @RequestParam(required = false) String volver,
                         HttpServletRequest request, Model model) {
        Optional<Usuario> encontrado = usuarioDao.findByCorreoIgnoreCase(correo.trim());
        // El mismo mensaje si el correo no existe o si la contraseña falla: no se revela cuál de los dos
        if (encontrado.isEmpty()
                || !passwordService.coincide(password, encontrado.get().getSal(), encontrado.get().getPasswordHash())) {
            auditoria.registrar(correo.trim().toLowerCase(), encontrado.map(u -> u.getRol().getCodigo()).orElse("VISITANTE"),
                    "LOGIN_FALLIDO", "Correo o contraseña incorrectos");
            model.addAttribute("error", ERROR_LOGIN);
            model.addAttribute("correo", correo);
            model.addAttribute("volver", volver);
            return "auth/login";
        }
        Usuario usuario = encontrado.get();
        if (!usuario.isActivo()) {
            auditoria.registrar(usuario.getCorreo(), usuario.getRol().getCodigo(), "LOGIN_FALLIDO", "Cuenta desactivada");
            model.addAttribute("error", "Tu cuenta está desactivada. Escribe a soporte para reactivarla.");
            model.addAttribute("correo", correo);
            return "auth/login";
        }
        usuario.setUltimoAcceso(LocalDateTime.now());
        usuarioDao.save(usuario);

        // Sesion nueva al entrar (evita reutilizar un identificador de sesion anterior)
        HttpSession anterior = request.getSession(false);
        if (anterior != null) {
            anterior.invalidate();
        }
        HttpSession sesion = request.getSession(true);
        sesion.setAttribute(SesionUsuario.ATRIBUTO, SesionUsuario.de(usuario));
        sesion.setMaxInactiveInterval(60 * 60);
        auditoria.registrar(usuario.getCorreo(), usuario.getRol().getCodigo(), "LOGIN", "Inicio de sesión");

        boolean volverValido = volver != null && volver.startsWith("/") && !volver.startsWith("//");
        return "redirect:" + (volverValido ? volver : "/panel");
    }

    @GetMapping("/logout")
    public String salir(HttpSession sesion, RedirectAttributes flash) {
        Object yo = sesion.getAttribute(SesionUsuario.ATRIBUTO);
        if (yo instanceof SesionUsuario u) {
            auditoria.registrar(u, "LOGOUT", "Cierre de sesión");
        }
        sesion.invalidate();
        Mensajes.ok(flash, "Cerraste sesión correctamente");
        return "redirect:/login";
    }

    @GetMapping("/registro")
    public String registro(Model model) {
        model.addAttribute("registro", new RegistroForm());
        return "auth/registro";
    }

    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("registro") RegistroForm form, BindingResult result,
                            RedirectAttributes flash) {
        if (form.getPassword() != null && !form.getPassword().isEmpty() && !PasswordService.cumplePolitica(form.getPassword())) {
            result.rejectValue("password", "password.debil", "Mínimo 8 caracteres, con al menos una letra y un número");
        }
        if (form.getConfirmar() != null && !form.getConfirmar().equals(form.getPassword())) {
            result.rejectValue("confirmar", "password.distinta", "Las contraseñas no coinciden");
        }
        if (form.getCorreo() != null && usuarioDao.existsByCorreoIgnoreCase(form.getCorreo())) {
            result.rejectValue("correo", "correo.repetido", "Ya existe una cuenta con ese correo");
        }
        if (result.hasErrors()) {
            return "auth/registro";
        }

        Usuario usuario = new Usuario();
        usuario.setNombre(form.getNombre());
        usuario.setCorreo(form.getCorreo());
        String sal = passwordService.nuevaSal();
        usuario.setSal(sal);
        usuario.setPasswordHash(passwordService.hash(form.getPassword(), sal));
        usuario.setRol(rolDao.findByCodigo(Rol.CLIENTE).orElseThrow());
        usuario.setFechaRegistro(LocalDateTime.now());
        usuarioDao.save(usuario);

        auditoria.registrar(usuario.getCorreo(), Rol.CLIENTE, "REGISTRO", "Nueva cuenta de Cliente: " + usuario.getNombre());
        boolean enviado = correoService.enviarBienvenida(usuario);
        Mensajes.ok(flash, enviado
                ? "Cuenta creada. Te enviamos un correo de bienvenida a " + usuario.getCorreo() + ". Ya puedes iniciar sesión."
                : "Cuenta creada. Ya puedes iniciar sesión.");
        return "redirect:/login";
    }
}
