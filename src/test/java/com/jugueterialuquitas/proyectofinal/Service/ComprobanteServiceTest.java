package com.jugueterialuquitas.proyectofinal.Service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import com.jugueterialuquitas.proyectofinal.Model.Cliente;
import com.jugueterialuquitas.proyectofinal.Model.Comprobante;
import com.jugueterialuquitas.proyectofinal.Model.Pago;
import com.jugueterialuquitas.proyectofinal.Model.Pedido;
import com.jugueterialuquitas.proyectofinal.Model.TipoDocumento;
import com.jugueterialuquitas.proyectofinal.Repository.ClienteRepository;
import com.jugueterialuquitas.proyectofinal.Repository.ComprobanteRepository;
import com.jugueterialuquitas.proyectofinal.Repository.DetallePedidoRepository;

@ExtendWith(MockitoExtension.class)
class ComprobanteServiceTest {

    @Mock ComprobanteRepository comprobanteRepository;
    @Mock DetallePedidoRepository detallePedidoRepository;
    @Mock ClienteRepository clienteRepository;

    private ComprobanteService service;
    private Pedido pedido;
    private Pago pago;

    @BeforeEach
    void setUp() {
        service = new ComprobanteService(comprobanteRepository, detallePedidoRepository, clienteRepository);
        Cliente cliente = new Cliente();
        cliente.setId(7);
        cliente.setNombre("Lucía");
        cliente.setApellido("Gómez");
        cliente.setNumeroDocumento("12345678");
        cliente.setTipoDocumento(new TipoDocumento("Documento Nacional de Identidad", "DNI", 8, 8));

        pedido = new Pedido();
        pedido.setId(81);
        pedido.setCliente(cliente);
        pedido.setSubtotal(new BigDecimal("100.00"));
        pedido.setIgv(new BigDecimal("18.00"));
        pedido.setTotal(new BigDecimal("118.00"));

        pago = new Pago();
        pago.setPedido(pedido);
        pago.setMetodoPago("YAPE");
        pago.setTipoComprobante("BOLETA");
        pago.setEstadoPago("APROBADO");
    }

    @Test
    void emiteBoletaUnaSolaVezParaPagoAprobado() {
        when(comprobanteRepository.findByPedido_Id(81)).thenReturn(Optional.empty());
        when(comprobanteRepository.saveAndFlush(any(Comprobante.class))).thenAnswer(invocation -> {
            Comprobante comprobante = invocation.getArgument(0);
            comprobante.setId(42);
            return comprobante;
        });
        when(comprobanteRepository.save(any(Comprobante.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ComprobanteService.ComprobanteResumen result = service.emitirParaPago(pago);

        assertEquals("B001", result.serie());
        assertEquals("00000042", result.numero());
        assertEquals("EMITIDO", result.estadoComprobante());
        assertEquals(new BigDecimal("118.00"), result.total());
        verify(comprobanteRepository).saveAndFlush(any(Comprobante.class));
    }

    @Test
    void rechazaEmitirComprobanteParaPagoPendiente() {
        pago.setEstadoPago("PENDIENTE");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.emitirParaPago(pago));

        assertEquals(409, ex.getStatusCode().value());
        verifyNoInteractions(comprobanteRepository);
    }

    @Test
    void noDuplicaComprobanteCuandoYaExiste() {
        Comprobante existente = new Comprobante();
        existente.setId(43);
        existente.setPedido(pedido);
        existente.setTipoComprobante("BOLETA");
        existente.setSerie("B001");
        existente.setNumero("00000043");
        existente.setMetodoPago("YAPE");
        existente.setEstadoComprobante("EMITIDO");
        when(comprobanteRepository.findByPedido_Id(81)).thenReturn(Optional.of(existente));

        ComprobanteService.ComprobanteResumen result = service.emitirParaPago(pago);

        assertEquals(43, result.idComprobante());
        verify(comprobanteRepository, never()).saveAndFlush(any(Comprobante.class));
        verify(comprobanteRepository, never()).save(any(Comprobante.class));
    }
}
