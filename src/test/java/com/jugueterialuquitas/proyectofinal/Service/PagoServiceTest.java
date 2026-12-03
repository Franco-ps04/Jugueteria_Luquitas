package com.jugueterialuquitas.proyectofinal.Service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.lenient;

import java.math.BigDecimal;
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
import com.jugueterialuquitas.proyectofinal.Model.Cliente;
import com.jugueterialuquitas.proyectofinal.Model.Pago;
import com.jugueterialuquitas.proyectofinal.Model.Pedido;
import com.jugueterialuquitas.proyectofinal.Repository.AdministradorRepository;
import com.jugueterialuquitas.proyectofinal.Repository.ClienteRepository;
import com.jugueterialuquitas.proyectofinal.Repository.PagoRepository;
import com.jugueterialuquitas.proyectofinal.Repository.PedidoRepository;

@ExtendWith(MockitoExtension.class)
class PagoServiceTest {

    @Mock PagoRepository pagoRepository;
    @Mock PedidoRepository pedidoRepository;
    @Mock ClienteRepository clienteRepository;
    @Mock AdministradorRepository administradorRepository;
    @Mock PedidoService pedidoService;
    @Mock ComprobanteService comprobanteService;

    private PagoService service;
    private Cliente cliente;
    private Pedido pedido;
    private Authentication clienteAuth;
    private Authentication adminAuth;

    @BeforeEach
    void setUp() {
        service = new PagoService(pagoRepository, pedidoRepository, clienteRepository,
                administradorRepository, pedidoService, comprobanteService);

        cliente = new Cliente();
        cliente.setId(10);
        cliente.setNombre("Ana");
        cliente.setApellido("Pérez");

        pedido = new Pedido();
        pedido.setId(50);
        pedido.setCliente(cliente);
        pedido.setEstadoPedido("PENDIENTE");
        pedido.setSubtotal(new BigDecimal("100.00"));
        pedido.setIgv(new BigDecimal("18.00"));
        pedido.setTotal(new BigDecimal("118.00"));

        clienteAuth = new TestingAuthenticationToken("cliente@test.com", "x", "ROLE_CLIENTE");
        adminAuth = new TestingAuthenticationToken("admin@test.com", "x", "ROLE_ADMINISTRADOR");

        lenient().when(clienteRepository.findByUsuario_CorreoElectronico("cliente@test.com"))
                .thenReturn(Optional.of(cliente));
        lenient().when(pedidoRepository.findByIdForUpdate(50)).thenReturn(Optional.of(pedido));
        lenient().when(pagoRepository.findByPedidoIdForUpdate(50)).thenReturn(Optional.empty());
        lenient().when(pagoRepository.saveAndFlush(any(Pago.class))).thenAnswer(invocation -> {
            Pago pago = invocation.getArgument(0);
            pago.setId(90);
            return pago;
        });
    }

    @Test
    void yapeConCodigoDeAprobacionApruebaPagoYEmiteComprobante() {
        PagoService.PagoResponse result = service.simular(
                new PagoService.SimularPagoRequest(50, "YAPE", "987654321", "123456", "BOLETA"), clienteAuth);

        assertEquals("APROBADO", result.estadoPago());
        assertEquals(new BigDecimal("118.00"), result.monto());
        assertNotNull(result.referencia());
        verify(comprobanteService).emitirParaPago(any(Pago.class));
        verify(pedidoService, never()).cancelarPorRechazoPago(any(), any());
    }

    @Test
    void plinConCodigoDeRechazoCancelaPedidoYDevuelveReserva() {
        PagoService.PagoResponse result = service.simular(
                new PagoService.SimularPagoRequest(50, "PLIN", "987654321", "000000", "BOLETA"), clienteAuth);

        assertEquals("RECHAZADO", result.estadoPago());
        verify(pedidoService).cancelarPorRechazoPago(50, clienteAuth);
        verify(comprobanteService, never()).emitirParaPago(any(Pago.class));
    }

    @Test
    void efectivoQuedaPendienteSinEmitirComprobante() {
        PagoService.PagoResponse result = service.simular(
                new PagoService.SimularPagoRequest(50, "EFECTIVO", null, null, "BOLETA"), clienteAuth);

        assertEquals("PENDIENTE", result.estadoPago());
        assertEquals("EFECTIVO", result.metodoPago());
        verify(comprobanteService, never()).emitirParaPago(any(Pago.class));
        verify(pedidoService, never()).cancelarPorRechazoPago(any(), any());
    }

    @Test
    void yapeRechazaCelularConFormatoIncorrecto() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.simular(
                new PagoService.SimularPagoRequest(50, "YAPE", "123", "123456", "BOLETA"), clienteAuth));
        assertEquals(400, ex.getStatusCode().value());
        verify(pagoRepository, never()).saveAndFlush(any(Pago.class));
    }

    @Test
    void yapeRechazaCodigoDePruebaNoReconocido() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.simular(
                new PagoService.SimularPagoRequest(50, "YAPE", "987654321", "654321", "BOLETA"), clienteAuth));
        assertEquals(400, ex.getStatusCode().value());
        verify(pagoRepository, never()).saveAndFlush(any(Pago.class));
    }

    @Test
    void confirmarEfectivoRechazaImporteMenorAlTotal() {
        Pago pago = pagoEfectivoPendiente();
        when(administradorRepository.findByUsuario_CorreoElectronico("admin@test.com"))
                .thenReturn(Optional.of(new Administrador()));
        when(pagoRepository.findById(90)).thenReturn(Optional.of(pago));
        when(pagoRepository.findByIdForUpdate(90)).thenReturn(Optional.of(pago));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.confirmarEfectivo(90,
                        new PagoService.ConfirmarEfectivoRequest(new BigDecimal("100.00")), adminAuth));

        assertEquals(400, ex.getStatusCode().value());
        assertEquals("PENDIENTE", pago.getEstadoPago());
        verify(comprobanteService, never()).emitirParaPago(any(Pago.class));
    }

    @Test
    void confirmarEfectivoCalculaVueltoYEmiteComprobante() {
        Pago pago = pagoEfectivoPendiente();
        Administrador admin = new Administrador();
        admin.setId(3);
        when(administradorRepository.findByUsuario_CorreoElectronico("admin@test.com"))
                .thenReturn(Optional.of(admin));
        when(pagoRepository.findById(90)).thenReturn(Optional.of(pago));
        when(pagoRepository.findByIdForUpdate(90)).thenReturn(Optional.of(pago));
        when(pagoRepository.save(any(Pago.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PagoService.PagoResponse result = service.confirmarEfectivo(90,
                new PagoService.ConfirmarEfectivoRequest(new BigDecimal("120.00")), adminAuth);

        assertEquals("APROBADO", result.estadoPago());
        assertEquals(new BigDecimal("120.00"), result.montoRecibido());
        assertEquals(new BigDecimal("2.00"), result.vuelto());
        assertEquals(admin, pago.getAdministradorConfirmacion());
        verify(comprobanteService).emitirParaPago(pago);
    }


    @Test
    void unPagoYapeYaAprobadoNoPuedeVolverseRechazadoPorUnNuevoIntento() {
        Pago existente = new Pago();
        existente.setId(91);
        existente.setPedido(pedido);
        existente.setMetodoPago("YAPE");
        existente.setEstadoPago("APROBADO");
        existente.setTipoComprobante("BOLETA");
        existente.setMonto(new BigDecimal("118.00"));
        existente.setReferencia("SIM-YAPE-APROBADO");
        when(pagoRepository.findByPedidoIdForUpdate(50)).thenReturn(Optional.of(existente));

        PagoService.PagoResponse result = service.simular(
                new PagoService.SimularPagoRequest(50, "YAPE", "987654321", "000000", "BOLETA"), clienteAuth);

        assertEquals("APROBADO", result.estadoPago());
        verify(pagoRepository, never()).saveAndFlush(any(Pago.class));
        verify(pedidoService, never()).cancelarPorRechazoPago(any(), any());
    }

    private Pago pagoEfectivoPendiente() {
        Pago pago = new Pago();
        pago.setId(90);
        pedido.setEstadoPedido("LISTO_PARA_RECOJO");
        pago.setPedido(pedido);
        pago.setMetodoPago("EFECTIVO");
        pago.setEstadoPago("PENDIENTE");
        pago.setTipoComprobante("BOLETA");
        pago.setMonto(new BigDecimal("118.00"));
        pago.setReferencia("SIM-EFECTIVO-TEST");
        return pago;
    }
}
