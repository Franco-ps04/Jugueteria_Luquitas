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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import com.jugueterialuquitas.proyectofinal.Model.Administrador;
import com.jugueterialuquitas.proyectofinal.Model.Comprobante;
import com.jugueterialuquitas.proyectofinal.Model.Cliente;
import com.jugueterialuquitas.proyectofinal.Model.DetalleMovimiento;
import com.jugueterialuquitas.proyectofinal.Model.DetallePedido;
import com.jugueterialuquitas.proyectofinal.Model.MovimientoInventario;
import com.jugueterialuquitas.proyectofinal.Model.Pedido;
import com.jugueterialuquitas.proyectofinal.Model.Producto;
import com.jugueterialuquitas.proyectofinal.Model.Pago;
import com.jugueterialuquitas.proyectofinal.Model.TipoDocumento;
import com.jugueterialuquitas.proyectofinal.Repository.AdministradorRepository;
import com.jugueterialuquitas.proyectofinal.Repository.ClienteRepository;
import com.jugueterialuquitas.proyectofinal.Repository.DetalleMovimientoRepository;
import com.jugueterialuquitas.proyectofinal.Repository.DetallePedidoRepository;
import com.jugueterialuquitas.proyectofinal.Repository.MovimientoInventarioRepository;
import com.jugueterialuquitas.proyectofinal.Repository.PedidoRepository;
import com.jugueterialuquitas.proyectofinal.Repository.ProductoRepository;
import com.jugueterialuquitas.proyectofinal.Repository.PagoRepository;
import com.jugueterialuquitas.proyectofinal.Repository.ComprobanteRepository;

@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    @Mock AdministradorRepository administradorRepository;
    @Mock ClienteRepository clienteRepository;
    @Mock ProductoRepository productoRepository;
    @Mock PedidoRepository pedidoRepository;
    @Mock DetallePedidoRepository detalleRepository;
    @Mock MovimientoInventarioRepository movimientoRepository;
    @Mock DetalleMovimientoRepository detalleMovimientoRepository;
    @Mock PagoRepository pagoRepository;
    @Mock ComprobanteRepository comprobanteRepository;

    private PedidoService service;
    private Cliente cliente;
    private Producto producto;
    private Authentication clienteAuth;
    private Authentication adminAuth;

    @BeforeEach
    void setUp() {
        service = new PedidoService(administradorRepository, clienteRepository, productoRepository, pedidoRepository,
                detalleRepository, movimientoRepository, detalleMovimientoRepository, pagoRepository, comprobanteRepository);

        cliente = new Cliente();
        cliente.setId(1);
        cliente.setNombre("Ana");
        cliente.setApellido("Pérez");
        cliente.setNumeroDocumento("12345678");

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
        when(productoRepository.findByIdForUpdate(10)).thenReturn(Optional.of(producto));
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> {
            Pedido p = inv.getArgument(0);
            if (p.getId() == null) p.setId(200);
            return p;
        });
        when(detalleRepository.save(any(DetallePedido.class))).thenAnswer(inv -> inv.getArgument(0));
        when(detalleRepository.findByPedido_Id(200)).thenAnswer(inv -> List.of(detallePlaceholder(200, producto, 2)));
        when(movimientoRepository.save(any(MovimientoInventario.class))).thenAnswer(inv -> {
            MovimientoInventario movimiento = inv.getArgument(0);
            movimiento.setId(700);
            return movimiento;
        });
        when(detalleMovimientoRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
        /* when(detalleMovimientoRepository.findByMovimiento_IdOrderByIdAsc(700)).thenReturn(List.of()); */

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
        ArgumentCaptor<MovimientoInventario> movimientoCaptor = ArgumentCaptor.forClass(MovimientoInventario.class);
        verify(movimientoRepository).save(movimientoCaptor.capture());
        assertEquals("SALIDA", movimientoCaptor.getValue().getTipoMovimiento());
        assertEquals(200, movimientoCaptor.getValue().getPedido().getId());
        verify(detalleMovimientoRepository).saveAll(any());
    }

    @Test
    void crearPedidoRechazaItemsVacios() {
        when(clienteRepository.findByUsuario_CorreoElectronico("cliente@test.com")).thenReturn(Optional.of(cliente));
        PedidoService.CrearPedidoRequest request = new PedidoService.CrearPedidoRequest(null, List.of());
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(request, clienteAuth));
        assertEquals(400, ex.getStatusCode().value());
        verifyNoInteractions(pedidoRepository, productoRepository, detalleRepository,
                movimientoRepository, detalleMovimientoRepository);
    }

    @Test
    void crearPedidoRechazaStockInsuficiente() {
        producto.setStockActual(1);
        when(clienteRepository.findByUsuario_CorreoElectronico("cliente@test.com")).thenReturn(Optional.of(cliente));
        when(productoRepository.findByIdForUpdate(10)).thenReturn(Optional.of(producto));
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
    void facturaParaClienteDniSeRechazaAntesDeReservarStock() {
        cliente.setTipoDocumento(new TipoDocumento("Documento Nacional de Identidad", "DNI", 8, 8));
        when(clienteRepository.findByUsuario_CorreoElectronico("cliente@test.com"))
                .thenReturn(Optional.of(cliente));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(new PedidoService.CrearPedidoRequest(null,
                        List.of(new PedidoService.ItemRequest(10, 1)), "FACTURA"), clienteAuth));

        assertEquals(400, ex.getStatusCode().value());
        assertTrue(ex.getReason().contains("RUC"));
        verify(pedidoRepository, never()).save(any(Pedido.class));
        verifyNoInteractions(productoRepository, detalleRepository, movimientoRepository, detalleMovimientoRepository);
    }

    @Test
    void agregarDetalleAgregaProductoAUnPedidoPendiente() {
        Pedido pedido = pedido(100, cliente, "PENDIENTE");
        when(pedidoRepository.findByIdForUpdate(100)).thenReturn(Optional.of(pedido));
        when(clienteRepository.findByUsuario_CorreoElectronico("cliente@test.com")).thenReturn(Optional.of(cliente));
        when(productoRepository.findByIdForUpdate(10)).thenReturn(Optional.of(producto));
        when(detalleRepository.save(any(DetallePedido.class))).thenAnswer(inv -> inv.getArgument(0));
        when(detalleRepository.findByPedido_Id(100)).thenReturn(List.of(detallePlaceholder(100, producto, 1)));
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));
        when(movimientoRepository.save(any(MovimientoInventario.class))).thenAnswer(inv -> {
            MovimientoInventario movimiento = inv.getArgument(0);
            movimiento.setId(701);
            return movimiento;
        });
        when(detalleMovimientoRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
        /* when(detalleMovimientoRepository.findByMovimiento_IdOrderByIdAsc(701)).thenReturn(List.of()); */

        PedidoService.PedidoDetalleView result = service.agregarDetalle(100,
                new PedidoService.ItemRequest(10, 1), clienteAuth);

        assertEquals(100, result.pedido().idPedido());
        assertEquals(new BigDecimal("50.00"), result.pedido().subtotal());
        assertEquals(new BigDecimal("9.00"), result.pedido().igv());
        assertEquals(new BigDecimal("59.00"), result.pedido().total());
        assertEquals(9, producto.getStockActual());
        verify(productoRepository).save(producto);
        verify(detalleRepository).save(any(DetallePedido.class));
        verify(movimientoRepository).save(any(MovimientoInventario.class));
        verify(detalleMovimientoRepository).saveAll(any());
    }

    @Test
    void agregarDetalleRechazaPedidoNoPendiente() {
        Pedido pedido = pedido(100, cliente, "CONFIRMADO");
        when(pedidoRepository.findByIdForUpdate(100)).thenReturn(Optional.of(pedido));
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

    @Test
    void cancelarPedidoDevuelveStockYRegistraEntradaEnKardex() {
        Pedido pedido = pedido(100, cliente, "PENDIENTE");
        DetallePedido detalle = detalle(pedido, producto, 2);
        Administrador admin = new Administrador();
        admin.setId(5);
        admin.setNombre("Admin");
        admin.setApellido("Tienda");

        when(pedidoRepository.findByIdForUpdate(100)).thenReturn(Optional.of(pedido));
        when(administradorRepository.findByUsuario_CorreoElectronico("admin@test.com"))
                .thenReturn(Optional.of(admin));
        when(detalleRepository.findByPedido_Id(100)).thenReturn(List.of(detalle));
        when(productoRepository.findByIdForUpdate(10)).thenReturn(Optional.of(producto));
        when(movimientoRepository.save(any(MovimientoInventario.class))).thenAnswer(inv -> {
            MovimientoInventario movimiento = inv.getArgument(0);
            movimiento.setId(702);
            return movimiento;
        });
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));
        when(detalleMovimientoRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        PedidoService.PedidoDetalleView result = service.actualizarEstado(100,
                new PedidoService.EstadoPedidoRequest("CANCELADO"), adminAuth);

        assertEquals("CANCELADO", result.pedido().estadoPedido());
        assertEquals(12, producto.getStockActual());
        ArgumentCaptor<MovimientoInventario> movimientoCaptor = ArgumentCaptor.forClass(MovimientoInventario.class);
        verify(movimientoRepository).save(movimientoCaptor.capture());
        assertEquals("ENTRADA", movimientoCaptor.getValue().getTipoMovimiento());
        assertEquals(100, movimientoCaptor.getValue().getPedido().getId());
        assertEquals(admin, movimientoCaptor.getValue().getAdministrador());
        ArgumentCaptor<Iterable> detallesCaptor = ArgumentCaptor.forClass(Iterable.class);
        verify(detalleMovimientoRepository).saveAll(detallesCaptor.capture());
        DetalleMovimiento detalleDevuelto = (DetalleMovimiento) detallesCaptor.getValue().iterator().next();
        assertEquals(10, detalleDevuelto.getStockAnterior());
        assertEquals(12, detalleDevuelto.getStockPosterior());
    }

    @Test
    void cancelarPedidoListoAnulaPagoYComprobanteYDevuelveStock() {
        Pedido pedido = pedido(102, cliente, "LISTO_PARA_RECOJO");
        DetallePedido detalle = detalle(pedido, producto, 2);
        Pago pago = new Pago();
        pago.setPedido(pedido);
        pago.setEstadoPago("APROBADO");
        Comprobante comprobante = new Comprobante();
        comprobante.setPedido(pedido);
        comprobante.setEstadoComprobante("EMITIDO");
        Administrador admin = new Administrador();
        admin.setId(5);

        when(pedidoRepository.findByIdForUpdate(102)).thenReturn(Optional.of(pedido));
        when(administradorRepository.findByUsuario_CorreoElectronico("admin@test.com"))
                .thenReturn(Optional.of(admin));
        when(detalleRepository.findByPedido_Id(102)).thenReturn(List.of(detalle));
        when(productoRepository.findByIdForUpdate(10)).thenReturn(Optional.of(producto));
        when(pagoRepository.findByPedidoIdForUpdate(102)).thenReturn(Optional.of(pago));
        when(comprobanteRepository.findByPedido_Id(102)).thenReturn(Optional.of(comprobante));
        when(movimientoRepository.save(any(MovimientoInventario.class))).thenAnswer(inv -> inv.getArgument(0));
        when(detalleMovimientoRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));

        PedidoService.PedidoDetalleView result = service.actualizarEstado(102,
                new PedidoService.EstadoPedidoRequest("CANCELADO"), adminAuth);

        assertEquals("CANCELADO", result.pedido().estadoPedido());
        assertEquals("ANULADO", pago.getEstadoPago());
        assertEquals("ANULADO", comprobante.getEstadoComprobante());
        assertEquals(12, producto.getStockActual());
        verify(movimientoRepository).save(any(MovimientoInventario.class));
    }

    @Test
    void repetirCancelacionNoDevuelveStockDosVeces() {
        Pedido pedido = pedido(100, cliente, "CANCELADO");
        when(pedidoRepository.findByIdForUpdate(100)).thenReturn(Optional.of(pedido));
        when(detalleRepository.findByPedido_Id(100)).thenReturn(List.of());

        PedidoService.PedidoDetalleView result = service.actualizarEstado(100,
                new PedidoService.EstadoPedidoRequest("CANCELADO"), adminAuth);

        assertEquals("CANCELADO", result.pedido().estadoPedido());
        verifyNoInteractions(administradorRepository, productoRepository, movimientoRepository, detalleMovimientoRepository);
    }


    @Test
    void pedidoPendientePuedeProcesarseCuandoPagoEstaAprobado() {
        Pedido pedido = pedido(120, cliente, "PENDIENTE");
        Pago pago = new Pago();
        pago.setEstadoPago("APROBADO");
        when(pedidoRepository.findByIdForUpdate(120)).thenReturn(Optional.of(pedido));
        when(pagoRepository.findByPedido_Id(120)).thenReturn(Optional.of(pago));
        when(detalleRepository.findByPedido_Id(120)).thenReturn(List.of());
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));

        PedidoService.PedidoDetalleView result = service.actualizarEstado(120,
                new PedidoService.EstadoPedidoRequest("PROCESANDO"), adminAuth);

        assertEquals("PROCESANDO", result.pedido().estadoPedido());
        verify(pagoRepository).findByPedido_Id(120);
    }

    @Test
    void pedidoPendienteNoPuedeProcesarseConPagoPendiente() {
        Pedido pedido = pedido(121, cliente, "PENDIENTE");
        Pago pago = new Pago();
        pago.setEstadoPago("PENDIENTE");
        when(pedidoRepository.findByIdForUpdate(121)).thenReturn(Optional.of(pedido));
        when(pagoRepository.findByPedido_Id(121)).thenReturn(Optional.of(pago));
        /* when(detalleRepository.findByPedido_Id(121)).thenReturn(List.of()); */

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.actualizarEstado(121,
                        new PedidoService.EstadoPedidoRequest("PROCESANDO"), adminAuth));

        assertEquals(409, ex.getStatusCode().value());
        assertEquals("PENDIENTE", pedido.getEstadoPedido());
        verify(pedidoRepository, never()).save(any(Pedido.class));
    }

    @Test
    void pedidoPendienteNoPuedeCompletarseDirectamente() {
        Pedido pedido = pedido(100, cliente, "PENDIENTE");
        when(pedidoRepository.findByIdForUpdate(100)).thenReturn(Optional.of(pedido));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.actualizarEstado(100, new PedidoService.EstadoPedidoRequest("COMPLETADO"), adminAuth));

        assertEquals(409, ex.getStatusCode().value());
        verifyNoInteractions(administradorRepository, productoRepository, movimientoRepository);
    }

    @Test
    void listadoAdministrativoYVentasSoloSonParaAdmin() {
        when(pedidoRepository.findAllByOrderByFechaPedidoDesc()).thenReturn(List.of(pedido(100, cliente, "PENDIENTE")));
        Pedido completado = pedido(101, cliente, "COMPLETADO");
        Pago pagoAprobado = new Pago();
        pagoAprobado.setEstadoPago("APROBADO");
        when(pedidoRepository.findByEstadoPedidoIgnoreCaseOrderByFechaPedidoDesc("COMPLETADO"))
                .thenReturn(List.of(completado));
        when(pagoRepository.findByPedido_Id(101)).thenReturn(Optional.of(pagoAprobado));

        assertEquals(1, service.listarTodosParaAdmin(adminAuth).size());
        assertEquals(1, service.listarVentas(adminAuth).size());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.listarTodosParaAdmin(clienteAuth));
        assertEquals(403, ex.getStatusCode().value());
    }


    @Test
    void efectivoPendientePuedePasarAProcesandoYListoParaRecojo() {
        Pedido pedido = pedido(130, cliente, "PENDIENTE");
        Pago pago = new Pago();
        pago.setMetodoPago("EFECTIVO");
        pago.setEstadoPago("PENDIENTE");
        when(pedidoRepository.findByIdForUpdate(130)).thenReturn(Optional.of(pedido));
        when(pagoRepository.findByPedido_Id(130)).thenReturn(Optional.of(pago));
        when(detalleRepository.findByPedido_Id(130)).thenReturn(List.of());
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));

        PedidoService.PedidoDetalleView procesando = service.actualizarEstado(130,
                new PedidoService.EstadoPedidoRequest("PROCESANDO"), adminAuth);
        assertEquals("PROCESANDO", procesando.pedido().estadoPedido());

        pedido.setEstadoPedido("PROCESANDO");
        PedidoService.PedidoDetalleView listo = service.actualizarEstado(130,
                new PedidoService.EstadoPedidoRequest("LISTO_PARA_RECOJO"), adminAuth);
        assertEquals("LISTO_PARA_RECOJO", listo.pedido().estadoPedido());
        assertNotNull(pedido.getFechaListoRecojo());
    }

    @Test
    void confirmarRetiroRequiereNumeroPedidoDocumentoYPagoAprobado() {
        Pedido pedido = pedido(140, cliente, "LISTO_PARA_RECOJO");
        Pago pago = new Pago();
        pago.setEstadoPago("APROBADO");
        when(pedidoRepository.findByIdForUpdate(140)).thenReturn(Optional.of(pedido));
        when(pagoRepository.findByPedido_Id(140)).thenReturn(Optional.of(pago));
        when(detalleRepository.findByPedido_Id(140)).thenReturn(List.of());
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));

        PedidoService.PedidoDetalleView result = service.confirmarRetiro(140,
                new PedidoService.ConfirmarRetiroRequest(140, "12345678"), adminAuth);

        assertEquals("COMPLETADO", result.pedido().estadoPedido());
        assertNotNull(result.pedido().fechaEntrega());
    }

    @Test
    void confirmarRetiroRechazaDocumentoQueNoCoincide() {
        Pedido pedido = pedido(141, cliente, "LISTO_PARA_RECOJO");
        when(pedidoRepository.findByIdForUpdate(141)).thenReturn(Optional.of(pedido));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.confirmarRetiro(141,
                        new PedidoService.ConfirmarRetiroRequest(141, "87654321"), adminAuth));

        assertEquals(400, ex.getStatusCode().value());
        assertEquals("LISTO_PARA_RECOJO", pedido.getEstadoPedido());
        verifyNoInteractions(pagoRepository);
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
