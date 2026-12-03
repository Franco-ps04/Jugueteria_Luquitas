package com.jugueterialuquitas.proyectofinal.Controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import com.jugueterialuquitas.proyectofinal.Repository.*;
import com.jugueterialuquitas.proyectofinal.Service.*;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final CategoriaService categorias;
    private final CategoriaRepository catRepo;
    private final ProductoService productos;
    private final ClienteRepository clientes;

    public AdminController(CategoriaService c, CategoriaRepository cr, ProductoService p, ClienteRepository cl) {
        categorias = c;
        catRepo = cr;
        productos = p;
        clientes = cl;
    }

    @GetMapping({ "", "/" })
    public String raiz() {
        return "redirect:/admin/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model m) {
        m.addAttribute("totalCategorias", catRepo.count());
        m.addAttribute("totalProductos", productos.listarTodos().size());
        m.addAttribute("totalClientes", clientes.count());
        return "admin/dashboard";
    }

    @GetMapping("/categorias")
    public String categorias(Model m) {
        m.addAttribute("categorias", categorias.listarParaAdmin());
        return "admin/categorias";
    }

    @GetMapping("/productos")
    public String productos(Model m) {
        m.addAttribute("productos", productos.listarTodos());
        m.addAttribute("categorias", catRepo.findAll());
        return "admin/productos";
    }

    @GetMapping("/clientes")
    public String clientes(Model m) {
        m.addAttribute("clientes", clientes.findAll());
        return "admin/clientes";
    }
}
