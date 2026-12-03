package com.jugueterialuquitas.proyectofinal.Service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.jugueterialuquitas.proyectofinal.Model.Categoria;
import com.jugueterialuquitas.proyectofinal.Model.Producto;
import com.jugueterialuquitas.proyectofinal.Repository.CategoriaRepository;
import com.jugueterialuquitas.proyectofinal.Repository.ProductoRepository;

@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {

    @Mock
    ProductoRepository productoRepository;
    @Mock
    CategoriaRepository categoriaRepository;

    private ProductoService service;
    private Categoria categoria;

    @BeforeEach
    void setUp() {
        service = new ProductoService(productoRepository, categoriaRepository);
        categoria = new Categoria("Didácticos", "Juguetes educativos");
        categoria.setIdCategoria(1);
    }

    @Test
    void listarTodosDevuelveProductos() {
        Producto p = producto("Bloques", 1);
        when(productoRepository.findAll()).thenReturn(List.of(p));
        assertEquals(1, service.listarTodos().size());
    }

    @Test
    void buscarPorIdDevuelveProducto() {
        Producto p = producto("Rompecabezas", 2);
        when(productoRepository.findById(2)).thenReturn(Optional.of(p));
        assertSame(p, service.buscarPorId(2));
    }

    @Test
    void listarPorCategoriaUsaLaRelacion() {
        Producto p = producto("Juego", 1);
        when(productoRepository.findByCategoria_IdCategoria(1)).thenReturn(List.of(p));
        assertEquals(List.of(p), service.listarPorCategoria(1));
    }

    @Test
    void guardarAsociaLaCategoriaExistente() {
        Producto p = producto("  Bloques  ", null);
        p.setDescripcionPedagogica("  Descripción  ");
        p.setImagenUrl("  imagen.jpg  ");
        p.setCategoria(categoria);
        when(categoriaRepository.findById(1)).thenReturn(Optional.of(categoria));
        when(productoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Producto saved = service.guardar(p);

        assertSame(categoria, saved.getCategoria());
        assertEquals("Bloques", saved.getNombreJuguete());
        assertEquals("Descripción", saved.getDescripcionPedagogica());
        assertEquals("imagen.jpg", saved.getImagenUrl());
        assertEquals(0, saved.getStockActual(), "El stock inicial se administra desde Inventario.");
        verify(productoRepository).save(p);
    }

    @Test
    void guardarRechazaNombreVacio() {
        Producto p = producto("   ", null);
        p.setCategoria(categoria);
        assertThrows(IllegalArgumentException.class, () -> service.guardar(p));
        verifyNoInteractions(categoriaRepository, productoRepository);
    }

    @Test
    void guardarRechazaPrecioCero() {
        Producto p = producto("Bloques", null);
        p.setPrecio(new BigDecimal("0.00"));
        p.setCategoria(categoria);

        assertEquals("El precio debe ser mayor que cero.",
                assertThrows(IllegalArgumentException.class, () -> service.guardar(p)).getMessage());
        verifyNoInteractions(categoriaRepository, productoRepository);
    }

    @Test
    void guardarRechazaCategoriaInexistente() {
        Producto p = producto("Bloques", null);
        p.setCategoria(categoria);
        when(categoriaRepository.findById(1)).thenReturn(Optional.empty());
        assertEquals("La categoría seleccionada no existe.",
                assertThrows(IllegalArgumentException.class, () -> service.guardar(p)).getMessage());
    }

    @Test
    void actualizarConservaStockAunqueElRequestIncluyaOtroValor() {
        Producto existente = producto("Bloques", 10);
        existente.setStockActual(7);
        Producto datos = producto("Bloques edición", 10);
        datos.setStockActual(999);
        datos.setCategoria(categoria);
        when(productoRepository.findByIdForUpdate(10)).thenReturn(Optional.of(existente));
        when(categoriaRepository.findById(1)).thenReturn(Optional.of(categoria));
        when(productoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Producto result = service.actualizar(10, datos);

        assertEquals(7, result.getStockActual());
        assertEquals("Bloques edición", result.getNombreJuguete());
    }

    @Test
    void cambiarCategoriaActualizaRelacion() {
        Producto p = producto("Bloques", 10);
        Categoria nueva = new Categoria("Mesa", "Juegos de mesa");
        nueva.setIdCategoria(2);
        when(productoRepository.findByIdForUpdate(10)).thenReturn(Optional.of(p));
        when(categoriaRepository.findById(2)).thenReturn(Optional.of(nueva));
        when(productoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Producto result = service.cambiarCategoria(10, 2);

        assertSame(nueva, result.getCategoria());
        verify(productoRepository).save(p);
    }

    @Test
    void cambiarCategoriaRechazaProductoInexistente() {
        when(productoRepository.findByIdForUpdate(99)).thenReturn(Optional.empty());
        assertEquals(404, assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> service.cambiarCategoria(99, 2)).getStatusCode().value());
    }

    @Test
    void eliminarNoHaceDeleteSiNoExiste() {
        when(productoRepository.existsById(7)).thenReturn(false);
        service.eliminar(7);
        verify(productoRepository, never()).deleteById(7);
    }

    @Test
    void eliminarBorraSiExiste() {
        when(productoRepository.existsById(7)).thenReturn(true);
        service.eliminar(7);
        verify(productoRepository).deleteById(7);
    }

    private Producto producto(String nombre, Integer id) {
        Producto p = new Producto();
        p.setIdProducto(id);
        p.setNombreJuguete(nombre);
        p.setDescripcionPedagogica("Descripción válida");
        p.setPrecio(new BigDecimal("10.00"));
        p.setStockActual(10);
        return p;
    }
}
