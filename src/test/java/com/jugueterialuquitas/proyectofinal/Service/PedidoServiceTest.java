package com.jugueterialuquitas.proyectofinal.Service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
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

import com.jugueterialuquitas.proyectofinal.Model.Cliente;
import com.jugueterialuquitas.proyectofinal.Model.DetallePedido;
import com.jugueterialuquitas.proyectofinal.Model.Pedido;
import com.jugueterialuquitas.proyectofinal.Model.Producto;
import com.jugueterialuquitas.proyectofinal.Repository.ClienteRepository;
import com.jugueterialuquitas.proyectofinal.Repository.DetallePedidoRepository;
import com.jugueterialuquitas.proyectofinal.Repository.PedidoRepository;
import com.jugueterialuquitas.proyectofinal.Repository.ProductoRepository;

@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    @Mock ClienteRepository clienteRepository;
    @Mock ProductoRepository productoRepository;
    @Mock PedidoRepository pedidoRepository;
    @Mock DetallePedidoRepository detalleRepository;

    private PedidoService service;
    private Cliente cliente;
    private Producto producto;
    private Authentication clienteAuth;
    private Authentication adminAuth;

    @BeforeEach
    void setUp() {
        service = new PedidoService(clienteRepository, productoRepository, pedidoRepository, detalleRepository);

        cliente = new Cliente();
        cliente.setId(1);
        cliente.setNombre("Ana");
        cliente.setApellido("Pérez");

        producto = new Producto();
        producto.setIdProducto(10);
        producto.setNombreJuguete("Bloques");
        producto.setPrecio(new BigDecimal("50.00"));
        producto.setStockActual(10);

        clienteAuth = new TestingAuthenticationToken("cliente@test.com", "x", "ROLE_CLIENTE");
        adminAuth = new TestingAuthenticationToken("admin@test.com", "x", "ROLE_ADMINISTRADOR");
    }

    @Test
    void misPedidosConsultaPedidosDelClienteAutenticado() {
        when(clienteRepository.findByUsuario_CorreoElectronico("cliente@test.com")).thenReturn(Optional.of(cliente));
        Pedido pedido = pedido(100, cliente, "PENDIENTE");
        when(pedidoRepository.findByCliente_IdOrderByFechaPedidoDesc(1)).thenReturn(List.of(pedido));

        List<PedidoService.PedidoResumen> result = service.misPedidos(clienteAuth);

        assertEquals(1, result.size());
        assertEquals(100, result.get(0).idPedido());
        assertEquals("Ana Pérez", result.get(0).cliente());
    }

    @Test
    void pedidosDeClienteRechazaClienteAjeno() {
        when(clienteRepository.findById(2)).thenReturn(Optional.of(clienteAjeno(2)));
        when(clienteRepository.findByUsuario_CorreoElectronico("cliente@test.com")).thenReturn(Optional.of(cliente));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.pedidosDeCliente(2, clienteAuth));
        assertEquals(403, ex.getStatusCode().value());
    }

    @Test
    void obtenerDevuelvePedidoConDetallesComoAdmin() {
        Pedido pedido = pedido(100, cliente, "PENDIENTE");
        DetallePedido detalle = detalle(pedido, producto, 2);
        when(pedidoRepository.findById(100)).thenReturn(Optional.of(pedido));
        when(detalleRepository.findByPedido_Id(100)).thenReturn(List.of(detalle));

        PedidoService.PedidoDetalleView result = service.obtener(100, adminAuth);

        assertEquals(100, result.pedido().idPedido());
        assertEquals(1, result.detalles().size());
        assertEquals(new BigDecimal("100.00"), result.detalles().get(0).subtotal());
    }

    @Test
    void pedidosConProductoSoloAdminPuedeConsultarlos() {
        Pedido p = pedido(100, cliente, "PENDIENTE");
        DetallePedido d = detalle(p, producto, 1);
        when(productoRepository.existsById(10)).thenReturn(true);
        when(detalleRepository.findByProducto_IdProducto(10)).thenReturn(List.of(d));

        assertEquals(1, service.pedidosConProducto(10, adminAuth).size());
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.pedidosConProducto(10, clienteAuth));
        assertEquals(403, ex.getStatusCode().value());
    }

    @Test
    void crearPedidoClienteUsaSuClienteYDescuentaStock() {
        when(clienteRepository.findByUsuario_CorreoElectronico("cliente@test.com")).thenReturn(Optional.of(cliente));
        when(productoRepository.findById(10)).thenReturn(Optional.of(producto));
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> {
            Pedido p = inv.getArgument(0);
            if (p.getId() == null) p.setId(200);
            return p;
        });
        when(detalleRepository.save(any(DetallePedido.class))).thenAnswer(inv -> inv.getArgument(0));
        when(detalleRepository.findByPedido_Id(200)).thenAnswer(inv -> List.of(detallePlaceholder(200, producto, 2)));

        PedidoService.CrearPedidoRequest request = new PedidoService.CrearPedidoRequest(null,
                List.of(new PedidoService.ItemRequest(10, 2)));

        PedidoService.PedidoDetalleView result = service.crear(request, clienteAuth);

        assertEquals(200, result.pedido().idPedido());
        assertEquals("PENDIENTE", result.pedido().estadoPedido());
        assertEquals(new BigDecimal("100.00"), result.pedido().subtotal());
        assertEquals(new BigDecimal("18.00"), result.pedido().igv());
        assertEquals(new BigDecimal("118.00"), result.pedido().total());
        assertEquals(8, producto.getStockActual());
        verify(productoRepository).save(producto);
        verify(detalleRepository).save(any(DetallePedido.class));
    }

    @Test
    void crearPedidoRechazaItemsVacios() {
        when(clienteRepository.findByUsuario_CorreoElectronico("cliente@test.com")).thenReturn(Optional.of(cliente));
        PedidoService.CrearPedidoRequest request = new PedidoService.CrearPedidoRequest(null, List.of());
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(request, clienteAuth));
        assertEquals(400, ex.getStatusCode().value());
        verifyNoInteractions(pedidoRepository, productoRepository, detalleRepository);
    }

    @Test
    void crearPedidoRechazaStockInsuficiente() {
        producto.setStockActual(1);
        when(clienteRepository.findByUsuario_CorreoElectronico("cliente@test.com")).thenReturn(Optional.of(cliente));
        when(productoRepository.findById(10)).thenReturn(Optional.of(producto));
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> {
            Pedido p = inv.getArgument(0);
            p.setId(201);
            return p;
        });

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(new PedidoService.CrearPedidoRequest(null,
                        List.of(new PedidoService.ItemRequest(10, 2))), clienteAuth));
        assertEquals(400, ex.getStatusCode().value());
        verify(productoRepository, never()).save(any());
    }

    @Test
    void agregarDetalleAgregaProductoAUnPedidoPendiente() {
        Pedido pedido = pedido(100, cliente, "PENDIENTE");
        when(pedidoRepository.findById(100)).thenReturn(Optional.of(pedido));
        when(clienteRepository.findByUsuario_CorreoElectronico("cliente@test.com")).thenReturn(Optional.of(cliente));
        when(productoRepository.findById(10)).thenReturn(Optional.of(producto));
        when(detalleRepository.save(any(DetallePedido.class))).thenAnswer(inv -> inv.getArgument(0));
        when(detalleRepository.findByPedido_Id(100)).thenReturn(List.of(detallePlaceholder(100, producto, 1)));
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));

        PedidoService.PedidoDetalleView result = service.agregarDetalle(100,
                new PedidoService.ItemRequest(10, 1), clienteAuth);

        assertEquals(100, result.pedido().idPedido());
        assertEquals(new BigDecimal("50.00"), result.pedido().subtotal());
        assertEquals(new BigDecimal("9.00"), result.pedido().igv());
        assertEquals(new BigDecimal("59.00"), result.pedido().total());
        assertEquals(9, producto.getStockActual());
        verify(productoRepository).save(producto);
        verify(detalleRepository).save(any(DetallePedido.class));
    }

    @Test
    void agregarDetalleRechazaPedidoNoPendiente() {
        Pedido pedido = pedido(100, cliente, "CONFIRMADO");
        when(pedidoRepository.findById(100)).thenReturn(Optional.of(pedido));
        when(clienteRepository.findByUsuario_CorreoElectronico("cliente@test.com")).thenReturn(Optional.of(cliente));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.agregarDetalle(100, new PedidoService.ItemRequest(10, 1), clienteAuth));
        assertEquals(409, ex.getStatusCode().value());
        verifyNoInteractions(productoRepository, detalleRepository);
    }

    @Test
    void clienteSinAsociacionRecibe403() {
        when(clienteRepository.findByUsuario_CorreoElectronico("cliente@test.com")).thenReturn(Optional.empty());
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.misPedidos(clienteAuth));
        assertEquals(403, ex.getStatusCode().value());
    }

    private Pedido pedido(Integer id, Cliente cliente, String estado) {
        Pedido p = new Pedido();
        p.setId(id);
        p.setCliente(cliente);
        p.setFechaPedido(LocalDateTime.of(2026, 10, 14, 12, 0));
        p.setEstadoPedido(estado);
        p.setSubtotal(new BigDecimal("100.00"));
        p.setIgv(new BigDecimal("18.00"));
        p.setTotal(new BigDecimal("118.00"));
        return p;
    }

    private Cliente clienteAjeno(Integer id) {
        Cliente c = new Cliente();
        c.setId(id);
        c.setNombre("Luis");
        c.setApellido("Otro");
        return c;
    }

    private DetallePedido detalle(Pedido pedido, Producto producto, int cantidad) {
        DetallePedido d = new DetallePedido();
        d.setId(1);
        d.setPedido(pedido);
        d.setProducto(producto);
        d.setCantidad(cantidad);
        d.setPrecioUnitario(producto.getPrecio());
        d.setSubtotal(producto.getPrecio().multiply(BigDecimal.valueOf(cantidad)).setScale(2));
        return d;
    }

    private DetallePedido detallePlaceholder(Integer pedidoId, Producto producto, int cantidad) {
        Pedido p = new Pedido();
        p.setId(pedidoId);
        p.setCliente(cliente);
        p.setEstadoPedido("PENDIENTE");
        return detalle(p, producto, cantidad);
    }
}
