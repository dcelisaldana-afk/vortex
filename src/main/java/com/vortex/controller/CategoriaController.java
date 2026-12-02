package com.vortex.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.SessionAttribute;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.vortex.config.SesionUsuario;
import com.vortex.service.AuditoriaService;
import com.vortex.dao.CategoriaDao;
import com.vortex.dao.JuegoDao;
import com.vortex.entity.Categoria;

import jakarta.validation.Valid;

/**
 * HU-06 (Administrador). Tres paginas, como pide el curso:
 *  GET /categorias        dashboard de aterrizaje
 *  GET /categorias/nuevo  formulario (y /editar/{id})
 *  GET /categorias/lista  listado
 */
@Controller
@RequestMapping("/categorias")
public class CategoriaController {

    private final CategoriaDao categoriaDao;
    private final JuegoDao juegoDao;

    private final AuditoriaService auditoria;

    public CategoriaController(CategoriaDao categoriaDao, JuegoDao juegoDao, AuditoriaService auditoria) {
        this.auditoria = auditoria;
        this.categoriaDao = categoriaDao;
        this.juegoDao = juegoDao;
    }

    /** Cuantos juegos tiene cada categoria. */
    private Map<Long, Long> juegosPorCategoria(List<Categoria> categorias) {
        Map<Long, Long> mapa = new HashMap<>();
        for (Categoria c : categorias) {
            mapa.put(c.getId(), juegoDao.countByCategoriasId(c.getId()));
        }
        return mapa;
    }

    @GetMapping
    public String dashboard(Model model) {
        List<Categoria> categorias = categoriaDao.findAll(Sort.by("nombre"));
        Map<Long, Long> conteo = juegosPorCategoria(categorias);
        model.addAttribute("categorias", categorias);
        model.addAttribute("conteo", conteo);
        model.addAttribute("total", categorias.size());
        model.addAttribute("sinJuegos", conteo.values().stream().filter(n -> n == 0).count());
        model.addAttribute("maximo", conteo.values().stream().mapToLong(Long::longValue).max().orElse(0));
        return "categorias/dashboard";
    }

    @GetMapping("/lista")
    public String lista(Model model) {
        List<Categoria> categorias = categoriaDao.findAll(Sort.by("nombre"));
        model.addAttribute("categorias", categorias);
        model.addAttribute("conteo", juegosPorCategoria(categorias));
        return "categorias/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("categoria", new Categoria());
        return "categorias/form";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes flash) {
        Categoria categoria = categoriaDao.findById(id).orElse(null);
        if (categoria == null) {
            Mensajes.error(flash, "La categoría no existe");
            return "redirect:/categorias/lista";
        }
        model.addAttribute("categoria", categoria);
        return "categorias/form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("categoria") Categoria categoria, BindingResult result,
                          @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo, RedirectAttributes flash) {
        if (categoria.getNombre() != null && !categoria.getNombre().isBlank()) {
            boolean repetida = categoria.getId() == null
                    ? categoriaDao.existsByNombreIgnoreCase(categoria.getNombre())
                    : categoriaDao.existsByNombreIgnoreCaseAndIdNot(categoria.getNombre(), categoria.getId());
            if (repetida) {
                result.rejectValue("nombre", "nombre.repetido", "Ya existe una categoría con ese nombre");
            }
        }
        if (result.hasErrors()) {
            return "categorias/form";
        }
        boolean nueva = categoria.getId() == null;
        categoriaDao.save(categoria);
        auditoria.registrar(yo, nueva ? "CATEGORIA_CREADA" : "CATEGORIA_EDITADA", categoria.getNombre());
        Mensajes.ok(flash, nueva ? "Categoría creada" : "Categoría actualizada");
        return "redirect:/categorias/lista";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id, @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo,
                           RedirectAttributes flash) {
        if (!categoriaDao.existsById(id)) {
            Mensajes.error(flash, "La categoría no existe");
        } else if (juegoDao.existsByCategoriasId(id)) {
            Mensajes.error(flash, "No se puede eliminar: hay juegos con esta categoría. Quítasela primero a esos juegos.");
        } else {
            auditoria.registrar(yo, "CATEGORIA_ELIMINADA", categoriaDao.findById(id).map(Categoria::getNombre).orElse("#" + id));
            categoriaDao.deleteById(id);
            Mensajes.ok(flash, "Categoría eliminada");
        }
        return "redirect:/categorias/lista";
    }
}
