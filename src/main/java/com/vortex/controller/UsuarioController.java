package com.vortex.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.vortex.config.SesionUsuario;
import com.vortex.dao.EstudioDao;
import com.vortex.dao.RolDao;
import com.vortex.dao.UsuarioDao;
import com.vortex.entity.Rol;
import com.vortex.entity.Usuario;
import com.vortex.service.AuditoriaService;
import com.vortex.service.PasswordService;

import jakarta.validation.Valid;

/**
 * HU-03: el Administrador crea usuarios, les asigna uno de los 5 roles y los desactiva.
 * Soporte solo puede ver el listado (lo controla Permisos).
 *  GET /usuarios  dashboard  |  /usuarios/nuevo  formulario  |  /usuarios/lista  listado
 */
@Controller
@RequestMapping("/usuarios")
public class UsuarioController {

    private final UsuarioDao usuarioDao;
    private final RolDao rolDao;
    private final EstudioDao estudioDao;
    private final PasswordService passwordService;
    private final AuditoriaService auditoria;

    public UsuarioController(UsuarioDao usuarioDao, RolDao rolDao, EstudioDao estudioDao,
                             PasswordService passwordService, AuditoriaService auditoria) {
        this.auditoria = auditoria;
        this.usuarioDao = usuarioDao;
        this.rolDao = rolDao;
        this.estudioDao = estudioDao;
        this.passwordService = passwordService;
    }

    @GetMapping
    public String dashboard(Model model) {
        List<Rol> roles = rolDao.findAll(Sort.by("id"));
        model.addAttribute("roles", roles);
        model.addAttribute("total", usuarioDao.count());
        model.addAttribute("activos", usuarioDao.countByActivo(true));
        model.addAttribute("inactivos", usuarioDao.countByActivo(false));
        java.util.Map<String, Long> porRol = new java.util.LinkedHashMap<>();
        for (Rol r : roles) {
            porRol.put(r.getCodigo(), usuarioDao.countByRolCodigo(r.getCodigo()));
        }
        model.addAttribute("porRol", porRol);
        model.addAttribute("maximo", porRol.values().stream().mapToLong(Long::longValue).max().orElse(0));
        model.addAttribute("recientes", usuarioDao.findAll(Sort.by("fechaRegistro").descending()).stream().limit(5).toList());
        return "usuarios/dashboard";
    }

    @GetMapping("/lista")
    public String lista(@RequestParam(required = false) String q,
                        @RequestParam(required = false) String rol,
                        @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo, Model model) {
        String texto = (q == null) ? "" : q.trim().toLowerCase();
        List<Usuario> usuarios = usuarioDao.findAll(Sort.by("nombre")).stream()
                .filter(u -> texto.isEmpty() || u.getNombre().toLowerCase().contains(texto)
                        || u.getCorreo().contains(texto))
                .filter(u -> rol == null || rol.isEmpty() || u.getRol().getCodigo().equals(rol))
                .toList();
        model.addAttribute("usuarios", usuarios);
        model.addAttribute("roles", rolDao.findAll(Sort.by("id")));
        model.addAttribute("q", q == null ? "" : q.trim());
        model.addAttribute("rolFiltro", rol == null ? "" : rol);
        model.addAttribute("puedeGestionar", yo.es(Rol.ADMINISTRADOR));
        return "usuarios/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        cargarFormulario(model, new UsuarioForm());
        return "usuarios/form";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes flash) {
        Usuario u = usuarioDao.findById(id).orElse(null);
        if (u == null) {
            Mensajes.error(flash, "El usuario no existe");
            return "redirect:/usuarios/lista";
        }
        UsuarioForm form = new UsuarioForm();
        form.setId(u.getId());
        form.setNombre(u.getNombre());
        form.setCorreo(u.getCorreo());
        form.setRolId(u.getRol().getId());
        form.setEstudioId(u.getEstudio() == null ? null : u.getEstudio().getId());
        form.setActivo(u.isActivo());
        cargarFormulario(model, form);
        return "usuarios/form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("usuarioForm") UsuarioForm form, BindingResult result,
                          @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo,
                          Model model, RedirectAttributes flash) {
        boolean nuevo = form.getId() == null;
        Usuario usuario = nuevo ? new Usuario() : usuarioDao.findById(form.getId()).orElse(null);
        if (usuario == null) {
            Mensajes.error(flash, "El usuario no existe");
            return "redirect:/usuarios/lista";
        }

        // Correo unico
        if (form.getCorreo() != null && !form.getCorreo().isBlank()) {
            boolean repetido = nuevo
                    ? usuarioDao.existsByCorreoIgnoreCase(form.getCorreo())
                    : usuarioDao.existsByCorreoIgnoreCaseAndIdNot(form.getCorreo(), form.getId());
            if (repetido) {
                result.rejectValue("correo", "correo.repetido", "Ya existe una cuenta con ese correo");
            }
        }
        // Contraseña: obligatoria al crear; al editar solo si se escribe una nueva
        String password = form.getPassword() == null ? "" : form.getPassword();
        if (nuevo && password.isEmpty()) {
            result.rejectValue("password", "password.requerida", "Escribe una contraseña inicial");
        } else if (!password.isEmpty() && !PasswordService.cumplePolitica(password)) {
            result.rejectValue("password", "password.debil", "Mínimo 8 caracteres, con al menos una letra y un número");
        }
        // Rol y estudio: el Publicador debe tener estudio
        Rol rol = form.getRolId() == null ? null : rolDao.findById(form.getRolId()).orElse(null);
        if (form.getRolId() != null && rol == null) {
            result.rejectValue("rolId", "rol.invalido", "Rol no válido");
        }
        if (rol != null && rol.getCodigo().equals(Rol.PUBLICADOR) && form.getEstudioId() == null) {
            result.rejectValue("estudioId", "estudio.requerido", "Un Publicador debe pertenecer a un estudio");
        }
        // El Administrador no puede quitarse a si mismo el rol ni desactivarse (evita quedarse sin administrador)
        if (!nuevo && usuario.getId().equals(yo.getId())
                && (!form.isActivo() || rol == null || !rol.getCodigo().equals(Rol.ADMINISTRADOR))) {
            result.reject("propio", "No puedes desactivarte ni quitarte el rol de Administrador a ti mismo");
        }
        if (result.hasErrors()) {
            cargarFormulario(model, form);
            return "usuarios/form";
        }

        usuario.setNombre(form.getNombre());
        usuario.setCorreo(form.getCorreo());
        usuario.setRol(rol);
        usuario.setEstudio(rol.getCodigo().equals(Rol.PUBLICADOR)
                ? estudioDao.findById(form.getEstudioId()).orElse(null) : null);
        usuario.setActivo(form.isActivo());
        if (!password.isEmpty()) {
            String sal = passwordService.nuevaSal();
            usuario.setSal(sal);
            usuario.setPasswordHash(passwordService.hash(password, sal));
        }
        if (nuevo) {
            usuario.setFechaRegistro(LocalDateTime.now());
        }
        usuarioDao.save(usuario);
        auditoria.registrar(yo, nuevo ? "USUARIO_CREADO" : "USUARIO_EDITADO",
                usuario.getCorreo() + " · rol " + usuario.getRol().getNombre());
        Mensajes.ok(flash, nuevo ? "Usuario creado" : "Usuario actualizado");
        return "redirect:/usuarios/lista";
    }

    /** Activar o desactivar una cuenta (no se borran usuarios: se desactivan). */
    @PostMapping("/estado/{id}")
    public String cambiarEstado(@PathVariable Long id, @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo,
                                RedirectAttributes flash) {
        Usuario u = usuarioDao.findById(id).orElse(null);
        if (u == null) {
            Mensajes.error(flash, "El usuario no existe");
        } else if (u.getId().equals(yo.getId())) {
            Mensajes.error(flash, "No puedes desactivar tu propia cuenta");
        } else {
            u.setActivo(!u.isActivo());
            usuarioDao.save(u);
            auditoria.registrar(yo, u.isActivo() ? "USUARIO_ACTIVADO" : "USUARIO_DESACTIVADO", u.getCorreo());
            Mensajes.ok(flash, (u.isActivo() ? "Cuenta activada: " : "Cuenta desactivada: ") + u.getCorreo());
        }
        return "redirect:/usuarios/lista";
    }

    private void cargarFormulario(Model model, UsuarioForm form) {
        model.addAttribute("usuarioForm", form);
        model.addAttribute("roles", rolDao.findAll(Sort.by("id")));
        model.addAttribute("estudios", estudioDao.findAll(Sort.by("nombre")));
        Rol publicador = rolDao.findByCodigo(Rol.PUBLICADOR).orElse(null);
        model.addAttribute("idRolPublicador", publicador == null ? null : publicador.getId());
    }
}
