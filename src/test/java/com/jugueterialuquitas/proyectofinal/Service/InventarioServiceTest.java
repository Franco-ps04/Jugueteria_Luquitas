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
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import com.jugueterialuquitas.proyectofinal.Model.Administrador;
import com.jugueterialuquitas.proyectofinal.Model.Categoria;
import com.jugueterialuquitas.proyectofinal.Model.Producto;
import com.jugueterialuquitas.proyectofinal.Repository.AdministradorRepository;
import com.jugueterialuquitas.proyectofinal.Repository.DetalleMovimientoRepository;
import com.jugueterialuquitas.proyectofinal.Repository.MovimientoInventarioRepository;
import com.jugueterialuquitas.proyectofinal.Repository.ProductoRepository;

@ExtendWith(MockitoExtension.class)
class InventarioServiceTest {

    @Mock ProductoRepository productoRepository;
    @Mock MovimientoInventarioRepository movimientoRepository;
    @Mock DetalleMovimientoRepository detalleRepository;
    @Mock AdministradorRepository administradorRepository;

    private InventarioService service;
    private Producto producto;
    private Administrador administrador;
    private Authentication adminAuth;

    @BeforeEach
    void setUp() {
        service = new InventarioService(productoRepository, movimientoRepository,
                detalleRepository, administradorRepository);

        Categoria categoria = new Categoria("Didácticos", "Juguetes educativos");
        categoria.setIdCategoria(1);

        producto = new Producto();
        producto.setIdProducto(10);
        producto.setNombreJuguete("Bloques de construcción");
        producto.setPrecio(new BigDecimal("49.90"));
        producto.setStockActual(4);
        producto.setCategoria(categoria);

        administrador = new Administrador();
        administrador.setId(1);
        administrador.setNombre("María");
        administrador.setApellido("Ramos");
        adminAuth = new TestingAuthenticationToken("admin@test.com", "x", "ROLE_ADMINISTRADOR");
    }

    @Test
    void registrarEntradaActualizaStockYGuardaMovimiento() {
        when(administradorRepository.findByUsuario_CorreoElectronico("admin@test.com"))
                .thenReturn(Optional.of(administrador));
        when(productoRepository.findByIdForUpdate(10)).thenReturn(Optional.of(producto));
        when(movimientoRepository.save(any())).thenAnswer(inv -> {
            var movimiento = (com.jugueterialuquitas.proyectofinal.Model.MovimientoInventario) inv.getArgument(0);
            movimiento.setId(100);
            return movimiento;
        });
        when(detalleRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
        when(detalleRepository.findByMovimiento_IdOrderByIdAsc(100)).thenReturn(List.of());

        InventarioService.MovimientoView result = service.registrarEntrada(
                new InventarioService.RegistrarEntradaRequest(
                        "Reposición de mercadería", "Compra a proveedor",
                        List.of(new InventarioService.ItemEntradaRequest(10, 6))),
                adminAuth);

        assertEquals(10, producto.getStockActual());
        assertEquals("ENTRADA", result.tipoMovimiento());
        assertEquals("María Ramos", result.responsable());
        verify(productoRepository).save(producto);
        verify(movimientoRepository).save(any());
        verify(detalleRepository).saveAll(any());
    }

    @Test
    void registrarEntradaRechazaSolicitudNula() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.registrarEntrada(null, adminAuth));

        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(productoRepository, movimientoRepository, detalleRepository, administradorRepository);
    }

    @Test
    void registrarEntradaRechazaCantidadCero() {
        var request = new InventarioService.RegistrarEntradaRequest(
                "Reposición", null, List.of(new InventarioService.ItemEntradaRequest(10, 0)));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.registrarEntrada(request, adminAuth));

        assertEquals(400, error.getStatusCode().value());
        verify(productoRepository, never()).save(any());
        verify(movimientoRepository, never()).save(any());
    }

    @Test
    void registrarAjusteNoPermiteStockNegativo() {
        when(administradorRepository.findByUsuario_CorreoElectronico("admin@test.com"))
                .thenReturn(Optional.of(administrador));
        when(productoRepository.findByIdForUpdate(10)).thenReturn(Optional.of(producto));

        var request = new InventarioService.RegistrarAjusteRequest(
                10, 5, "DISMINUCION", "Diferencia de conteo físico", null);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.registrarAjuste(request, adminAuth));

        assertEquals(409, error.getStatusCode().value());
        assertEquals(4, producto.getStockActual());
        verify(movimientoRepository, never()).save(any());
        verify(productoRepository, never()).save(any());
    }

    @Test
    void registrarAjusteIncrementaStockYClasificaComoAjuste() {
        when(administradorRepository.findByUsuario_CorreoElectronico("admin@test.com"))
                .thenReturn(Optional.of(administrador));
        when(productoRepository.findByIdForUpdate(10)).thenReturn(Optional.of(producto));
        when(movimientoRepository.save(any())).thenAnswer(inv -> {
            var movimiento = (com.jugueterialuquitas.proyectofinal.Model.MovimientoInventario) inv.getArgument(0);
            movimiento.setId(101);
            return movimiento;
        });
        when(detalleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(detalleRepository.findByMovimiento_IdOrderByIdAsc(101)).thenReturn(List.of());

        var request = new InventarioService.RegistrarAjusteRequest(
                10, 3, "INCREMENTO", "Diferencia positiva en conteo físico", "Revisión de almacén");

        InventarioService.MovimientoView result = service.registrarAjuste(request, adminAuth);

        assertEquals(7, producto.getStockActual());
        assertEquals("AJUSTE", result.tipoMovimiento());
        verify(detalleRepository).save(any());
    }
}
