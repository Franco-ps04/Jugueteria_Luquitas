package com.jugueterialuquitas.proyectofinal.Service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.jugueterialuquitas.proyectofinal.Dto.CategoriaAdminView;
import com.jugueterialuquitas.proyectofinal.Model.Categoria;
import com.jugueterialuquitas.proyectofinal.Repository.CategoriaRepository;
import com.jugueterialuquitas.proyectofinal.Repository.ProductoRepository;

@ExtendWith(MockitoExtension.class)
class CategoriaServiceTest {

    @Mock CategoriaRepository categoriaRepository;
    @Mock ProductoRepository productoRepository;

    private CategoriaService service;

    @BeforeEach
    void setUp() {
        service = new CategoriaService(categoriaRepository, productoRepository);
    }

    @Test
    void listarTodasDevuelveCategorias() {
        Categoria c = new Categoria("Didácticos", "Educativos");
        when(categoriaRepository.findAll()).thenReturn(List.of(c));
        assertEquals(1, service.listarTodas().size());
    }

    @Test
    void buscarDevuelveCategoriaOseriaNull() {
        Categoria c = new Categoria("Mesa", "Juegos");
        when(categoriaRepository.findById(1)).thenReturn(Optional.of(c));
        assertSame(c, service.buscar(1));
        when(categoriaRepository.findById(2)).thenReturn(Optional.empty());
        assertNull(service.buscar(2));
    }

    @Test
    void listarParaAdminIncluyeCantidadDeProductos() {
        Categoria c = new Categoria("Didácticos", "Educativos");
        c.setIdCategoria(5);
        when(categoriaRepository.findAll()).thenReturn(List.of(c));
        when(productoRepository.countByCategoria_IdCategoria(5)).thenReturn(3L);

        List<CategoriaAdminView> result = service.listarParaAdmin();

        assertEquals(1, result.size());
        assertEquals(5, result.get(0).idCategoria());
        assertEquals(3L, result.get(0).cantidadProductos());
    }

    @Test
    void guardarNormalizaYGuardaCategoriaValida() {
        Categoria c = new Categoria("  Didácticos  ", "  Educativos  ");
        when(categoriaRepository.existsByNombreCategoriaIgnoreCase("Didácticos")).thenReturn(false);
        when(categoriaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Categoria result = service.guardar(c);

        assertEquals("Didácticos", result.getNombreCategoria());
        assertEquals("Educativos", result.getDescripcionCategoria());
        verify(categoriaRepository).save(c);
    }

    @Test
    void guardarRechazaNombreVacio() {
        Categoria c = new Categoria("   ", "desc");
        assertThrows(IllegalArgumentException.class, () -> service.guardar(c));
        verifyNoInteractions(categoriaRepository, productoRepository);
    }

    @Test
    void guardarRechazaNombreDuplicado() {
        Categoria actual = new Categoria("Didácticos", "Uno");
        actual.setIdCategoria(1);
        Categoria otra = new Categoria("didácticos", "Dos");
        otra.setIdCategoria(2);
        when(categoriaRepository.existsByNombreCategoriaIgnoreCase("didácticos")).thenReturn(true);
        when(categoriaRepository.findAll()).thenReturn(List.of(actual, otra));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.guardar(otra));
        assertEquals("Ya existe una categoría con ese nombre.", ex.getMessage());
    }

    @Test
    void eliminarRechazaCategoriaEnUso() {
        when(categoriaRepository.existsById(1)).thenReturn(true);
        when(productoRepository.existsByCategoria_IdCategoria(1)).thenReturn(true);

        assertThrows(CategoriaEnUsoException.class, () -> service.eliminar(1));
        verify(categoriaRepository, never()).deleteById(1);
    }

    @Test
    void eliminarBorraCategoriaLibre() {
        when(categoriaRepository.existsById(1)).thenReturn(true);
        when(productoRepository.existsByCategoria_IdCategoria(1)).thenReturn(false);
        service.eliminar(1);
        verify(categoriaRepository).deleteById(1);
    }
}
