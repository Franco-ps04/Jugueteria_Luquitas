package com.jugueterialuquitas.proyectofinal.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.jugueterialuquitas.proyectofinal.Model.Cliente;
import com.jugueterialuquitas.proyectofinal.Model.Comprobante;
import com.jugueterialuquitas.proyectofinal.Model.DetallePedido;
import com.jugueterialuquitas.proyectofinal.Model.Pago;
import com.jugueterialuquitas.proyectofinal.Repository.ClienteRepository;
import com.jugueterialuquitas.proyectofinal.Repository.ComprobanteRepository;
import com.jugueterialuquitas.proyectofinal.Repository.DetallePedidoRepository;

@Service
public class ComprobanteService {
    private final ComprobanteRepository comprobanteRepository;
    private final DetallePedidoRepository detallePedidoRepository;
    private final ClienteRepository clienteRepository;

    public ComprobanteService(ComprobanteRepository comprobanteRepository,
            DetallePedidoRepository detallePedidoRepository,
            ClienteRepository clienteRepository) {
        this.comprobanteRepository = comprobanteRepository;
        this.detallePedidoRepository = detallePedidoRepository;
        this.clienteRepository = clienteRepository;
    }

    public record ComprobanteResumen(Integer idComprobante, Integer idPedido, String tipoComprobante,
            String serie, String numero, LocalDateTime fechaEmision, String metodoPago,
            String estadoComprobante, String cliente, String documento, String correo,
            BigDecimal subtotal, BigDecimal igv, BigDecimal total,
            String estadoPedido, String modalidadEntrega) {}

    public record ComprobanteDetalleItem(Integer idDetalle, String producto, Integer cantidad,
            BigDecimal precioUnitario, BigDecimal subtotal) {}

    public record ComprobanteDetalleView(ComprobanteResumen comprobante,
            List<ComprobanteDetalleItem> detalles) {}

    /** Emite un comprobante académico una sola vez, únicamente para pagos aprobados. */
    @Transactional
    public ComprobanteResumen emitirParaPago(Pago pago) {
        if (pago == null || !"APROBADO".equals(pago.getEstadoPago())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Solo se puede emitir un comprobante cuando el pago está aprobado.");
        }
        Integer idPedido = pago.getPedido().getId();
        Comprobante existente = comprobanteRepository.findByPedido_Id(idPedido).orElse(null);
        if (existente != null) return resumen(existente);

        Comprobante comprobante = new Comprobante();
        comprobante.setPedido(pago.getPedido());
        comprobante.setTipoComprobante(pago.getTipoComprobante());
        comprobante.setSerie("FACTURA".equals(pago.getTipoComprobante()) ? "F001" : "B001");
        comprobante.setNumero("PENDIENTE");
        comprobante.setMetodoPago(pago.getMetodoPago());
        comprobante.setEstadoComprobante("EMITIDO");
        comprobante = comprobanteRepository.saveAndFlush(comprobante);
        comprobante.setNumero(String.format("%08d", comprobante.getId()));
        comprobante = comprobanteRepository.save(comprobante);
        return resumen(comprobante);
    }

    @Transactional(readOnly = true)
    public List<ComprobanteResumen> misComprobantes(Authentication auth) {
        Cliente cliente = clienteActual(auth);
        return comprobanteRepository.findByPedido_Cliente_IdOrderByFechaEmisionDesc(cliente.getId())
                .stream().map(this::resumen).toList();
    }

    @Transactional(readOnly = true)
    public List<ComprobanteResumen> listarTodos(Authentication auth) {
        exigirAdministrador(auth);
        return comprobanteRepository.findAllByOrderByFechaEmisionDesc().stream().map(this::resumen).toList();
    }

    @Transactional(readOnly = true)
    public ComprobanteDetalleView obtener(Integer idComprobante, Authentication auth) {
        Comprobante comprobante = comprobanteRepository.findById(idComprobante)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El comprobante no existe."));
        validarAcceso(auth, comprobante);
        List<ComprobanteDetalleItem> detalles = detallePedidoRepository.findByPedido_Id(comprobante.getPedido().getId())
                .stream().map(this::detalle).toList();
        return new ComprobanteDetalleView(resumen(comprobante), detalles);
    }

    @Transactional(readOnly = true)
    public ComprobanteResumen resumenPorPedido(Integer idPedido) {
        return comprobanteRepository.findByPedido_Id(idPedido).map(this::resumen).orElse(null);
    }

    private ComprobanteDetalleItem detalle(DetallePedido detalle) {
        return new ComprobanteDetalleItem(detalle.getId(), detalle.getProducto().getNombreJuguete(),
                detalle.getCantidad(), detalle.getPrecioUnitario(), detalle.getSubtotal());
    }

    private ComprobanteResumen resumen(Comprobante comprobante) {
        var pedido = comprobante.getPedido();
        Cliente cliente = pedido.getCliente();
        String documento = cliente.getTipoDocumento().getAbreviatura() + " " + cliente.getNumeroDocumento();
        String correo = cliente.getUsuario() != null ? cliente.getUsuario().getCorreoElectronico() : "";
        return new ComprobanteResumen(comprobante.getId(), pedido.getId(), comprobante.getTipoComprobante(),
                comprobante.getSerie(), comprobante.getNumero(), comprobante.getFechaEmision(),
                comprobante.getMetodoPago(), comprobante.getEstadoComprobante(),
                cliente.getNombre() + " " + cliente.getApellido(), documento, correo,
                pedido.getSubtotal(), pedido.getIgv(), pedido.getTotal(),
                pedido.getEstadoPedido(), pedido.getModalidadEntrega());
    }

    private Cliente clienteActual(Authentication auth) {
        if (auth == null || auth.getName() == null)
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión.");
        return clienteRepository.findByUsuario_CorreoElectronico(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Tu usuario no tiene un cliente asociado."));
    }

    private boolean esAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMINISTRADOR".equals(a.getAuthority()));
    }

    private void exigirAdministrador(Authentication auth) {
        if (!esAdmin(auth)) throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Solo el administrador puede consultar todos los comprobantes.");
    }

    private void validarAcceso(Authentication auth, Comprobante comprobante) {
        if (esAdmin(auth)) return;
        Cliente cliente = clienteActual(auth);
        if (!cliente.getId().equals(comprobante.getPedido().getCliente().getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No puedes consultar el comprobante de otro cliente.");
    }
}
