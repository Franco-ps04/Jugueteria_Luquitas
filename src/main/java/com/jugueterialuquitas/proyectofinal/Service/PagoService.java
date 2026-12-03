package com.jugueterialuquitas.proyectofinal.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.jugueterialuquitas.proyectofinal.Model.Administrador;
import com.jugueterialuquitas.proyectofinal.Model.Cliente;
import com.jugueterialuquitas.proyectofinal.Model.Pago;
import com.jugueterialuquitas.proyectofinal.Model.Pedido;
import com.jugueterialuquitas.proyectofinal.Repository.AdministradorRepository;
import com.jugueterialuquitas.proyectofinal.Repository.ClienteRepository;
import com.jugueterialuquitas.proyectofinal.Repository.PagoRepository;
import com.jugueterialuquitas.proyectofinal.Repository.PedidoRepository;

@Service
public class PagoService {
    private static final String CODIGO_APROBADO = "123456";
    private static final String CODIGO_RECHAZADO = "000000";

    private final PagoRepository pagoRepository;
    private final PedidoRepository pedidoRepository;
    private final ClienteRepository clienteRepository;
    private final AdministradorRepository administradorRepository;
    private final PedidoService pedidoService;
    private final ComprobanteService comprobanteService;

    public PagoService(PagoRepository pagoRepository, PedidoRepository pedidoRepository,
            ClienteRepository clienteRepository, AdministradorRepository administradorRepository,
            PedidoService pedidoService, ComprobanteService comprobanteService) {
        this.pagoRepository = pagoRepository;
        this.pedidoRepository = pedidoRepository;
        this.clienteRepository = clienteRepository;
        this.administradorRepository = administradorRepository;
        this.pedidoService = pedidoService;
        this.comprobanteService = comprobanteService;
    }

    public record SimularPagoRequest(Integer idPedido, String metodoPago, String celular,
            String codigoPrueba, String tipoComprobante) {}
    public record ConfirmarEfectivoRequest(BigDecimal montoRecibido) {}
    public record PagoResponse(Integer idPago, Integer idPedido, String cliente,
            String metodoPago, String estadoPago, BigDecimal monto, String celular,
            String referencia, LocalDateTime fechaSolicitud, LocalDateTime fechaConfirmacion,
            BigDecimal montoRecibido, BigDecimal vuelto, String tipoComprobante,
            ComprobanteService.ComprobanteResumen comprobante, String mensaje) {}

    /** Simula Yape/Plin o registra efectivo pendiente. Nunca recibe ni calcula el importe desde Angular. */
    @Transactional
    public PagoResponse simular(SimularPagoRequest request, Authentication auth) {
        exigirCliente(auth);
        if (request == null || request.idPedido() == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona un pedido válido.");

        String metodo = normalizar(request.metodoPago());
        String tipo = normalizar(request.tipoComprobante());
        if (!List.of("YAPE", "PLIN", "EFECTIVO").contains(metodo))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El método de pago no es válido.");
        if (!List.of("BOLETA", "FACTURA").contains(tipo))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona boleta o factura.");

        Cliente cliente = clienteActual(auth);
        Pedido pedido = pedidoRepository.findByIdForUpdate(request.idPedido())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El pedido no existe."));
        if (!cliente.getId().equals(pedido.getCliente().getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "El pedido no pertenece a tu cuenta.");

        Pago existente = pagoRepository.findByPedidoIdForUpdate(pedido.getId()).orElse(null);
        if (existente != null) {
            if (!existente.getMetodoPago().equals(metodo) || !existente.getTipoComprobante().equals(tipo))
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Este pedido ya tiene un intento de pago registrado. No se puede cambiar el método.");
            return respuesta(existente, mensajeExistente(existente));
        }

        if (!"PENDIENTE".equalsIgnoreCase(pedido.getEstadoPedido()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Solo se puede registrar el pago de un pedido pendiente.");
        if (pedido.getTotal() == null || pedido.getTotal().compareTo(BigDecimal.ZERO) <= 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El pedido no tiene un importe válido.");

        validarTipoComprobante(cliente, tipo);
        String celular = null;
        String codigo = null;
        if ("YAPE".equals(metodo) || "PLIN".equals(metodo)) {
            celular = request.celular() == null ? "" : request.celular().trim();
            codigo = request.codigoPrueba() == null ? "" : request.codigoPrueba().trim();
            if (!celular.matches("9\\d{8}"))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Ingresa un celular peruano válido de 9 dígitos que comience con 9.");
            if (!codigo.matches("\\d{6}"))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "El código de simulación debe contener exactamente 6 dígitos.");
            if (!CODIGO_APROBADO.equals(codigo) && !CODIGO_RECHAZADO.equals(codigo))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Código de prueba no reconocido. Usa 123456 para aprobar o 000000 para simular un rechazo.");
        }

        Pago pago = new Pago();
        pago.setPedido(pedido);
        pago.setMetodoPago(metodo);
        pago.setTipoComprobante(tipo);
        pago.setMonto(pedido.getTotal().setScale(2, RoundingMode.HALF_UP));
        pago.setCelular(celular);
        pago.setReferencia("SIM-" + metodo + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        pago.setEstadoPago("EFECTIVO".equals(metodo) ? "PENDIENTE" :
                (CODIGO_APROBADO.equals(codigo) ? "APROBADO" : "RECHAZADO"));
        if (!"PENDIENTE".equals(pago.getEstadoPago())) pago.setFechaConfirmacion(LocalDateTime.now());
        pago = pagoRepository.saveAndFlush(pago);

        if ("RECHAZADO".equals(pago.getEstadoPago())) {
            // Cancela la reserva y registra la entrada de reversión en el Kardex dentro de esta transacción.
            pedidoService.cancelarPorRechazoPago(pedido.getId(), auth);
            return respuesta(pago, "El pago simulado fue rechazado. El pedido se canceló y el stock fue devuelto.");
        }

        if ("APROBADO".equals(pago.getEstadoPago())) {
            comprobanteService.emitirParaPago(pago);
            return respuesta(pago, "Pago aprobado. El comprobante fue emitido.");
        }
        return respuesta(pago, "Pedido registrado para recojo en tienda. El efectivo se confirmará cuando el cliente retire sus productos.");
    }

    /** Confirma el efectivo recibido en tienda cuando el pedido está listo para recojo. */
    @Transactional
    public PagoResponse confirmarEfectivo(Integer idPago, ConfirmarEfectivoRequest request, Authentication auth) {
        Administrador administrador = administradorRepository.findByUsuario_CorreoElectronico(auth == null ? null : auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "No se encontró el perfil de administrador para confirmar el efectivo."));
        Pago referenciaPago = pagoRepository.findById(idPago)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El registro de pago no existe."));
        // Mantiene el mismo orden de bloqueo que la cancelación: pedido y luego pago.
        Pedido pedidoBloqueado = pedidoRepository.findByIdForUpdate(referenciaPago.getPedido().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El pedido no existe."));
        Pago pago = pagoRepository.findByIdForUpdate(idPago)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El registro de pago no existe."));
        if (!"EFECTIVO".equals(pago.getMetodoPago()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo se puede confirmar un pago en efectivo desde esta opción.");
        if ("APROBADO".equals(pago.getEstadoPago()))
            return respuesta(pago, "El pago ya estaba confirmado.");
        if (!"PENDIENTE".equals(pago.getEstadoPago()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El pago ya no está pendiente de confirmación.");
        if (!"LISTO_PARA_RECOJO".equalsIgnoreCase(pedidoBloqueado.getEstadoPedido()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El efectivo se confirma cuando el pedido está LISTO_PARA_RECOJO y el cliente acude a la tienda.");
        if (request == null || request.montoRecibido() == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ingresa el importe recibido.");

        BigDecimal recibido = request.montoRecibido();
        if (recibido.compareTo(BigDecimal.ZERO) <= 0 || recibido.scale() > 2 || recibido.precision() > 10)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El importe recibido debe ser positivo y tener como máximo dos decimales.");
        if (recibido.compareTo(pago.getMonto()) < 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El importe recibido no cubre el total del pedido.");

        pago.setMontoRecibido(recibido.setScale(2, RoundingMode.HALF_UP));
        pago.setVuelto(recibido.subtract(pago.getMonto()).setScale(2, RoundingMode.HALF_UP));
        pago.setEstadoPago("APROBADO");
        pago.setFechaConfirmacion(LocalDateTime.now());
        pago.setAdministradorConfirmacion(administrador);
        pago = pagoRepository.save(pago);
        comprobanteService.emitirParaPago(pago);
        return respuesta(pago, "Efectivo recibido y confirmado. El comprobante fue emitido.");
    }

    @Transactional(readOnly = true)
    public List<PagoResponse> listarAdmin(Authentication auth) {
        exigirAdministrador(auth);
        return pagoRepository.findAllByOrderByFechaSolicitudDesc().stream()
                .map(p -> respuesta(p, null)).toList();
    }

    @Transactional(readOnly = true)
    public List<PagoResponse> misPagos(Authentication auth) {
        Cliente cliente = clienteActual(auth);
        return pagoRepository.findByPedido_Cliente_IdOrderByFechaSolicitudDesc(cliente.getId()).stream()
                .map(p -> respuesta(p, null)).toList();
    }

    @Transactional(readOnly = true)
    public PagoResponse porPedido(Integer idPedido, Authentication auth) {
        Pedido pedido = pedidoRepository.findById(idPedido)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El pedido no existe."));
        if (!esAdmin(auth) && !clienteActual(auth).getId().equals(pedido.getCliente().getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes consultar el pago de otro pedido.");
        Pago pago = pagoRepository.findByPedido_Id(idPedido)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El pedido todavía no tiene un pago registrado."));
        return respuesta(pago, null);
    }

    private PagoResponse respuesta(Pago pago, String mensaje) {
        var pedido = pago.getPedido();
        var cliente = pedido.getCliente();
        return new PagoResponse(pago.getId(), pedido.getId(), cliente.getNombre() + " " + cliente.getApellido(),
                pago.getMetodoPago(), pago.getEstadoPago(), pago.getMonto(), pago.getCelular(), pago.getReferencia(),
                pago.getFechaSolicitud(), pago.getFechaConfirmacion(), pago.getMontoRecibido(), pago.getVuelto(),
                pago.getTipoComprobante(), comprobanteService.resumenPorPedido(pedido.getId()), mensaje);
    }

    private String mensajeExistente(Pago pago) {
        return switch (pago.getEstadoPago()) {
            case "APROBADO" -> "Este pago ya fue aprobado y no se duplicó la operación.";
            case "RECHAZADO" -> "Este intento ya fue rechazado. El pedido quedó cancelado.";
            case "ANULADO" -> "Este pago fue anulado.";
            default -> "El pago en efectivo sigue pendiente de confirmación.";
        };
    }

    private void validarTipoComprobante(Cliente cliente, String tipo) {
        if ("FACTURA".equals(tipo)) {
            String documento = cliente.getTipoDocumento() == null ? "" : cliente.getTipoDocumento().getAbreviatura();
            if (!"RUC10".equals(documento) && !"RUC20".equals(documento))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La factura está disponible únicamente para clientes registrados con RUC.");
        }
    }

    private String normalizar(String valor) {
        return valor == null ? "" : valor.trim().toUpperCase();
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

    private void exigirCliente(Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || esAdmin(auth))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "El checkout está disponible únicamente para clientes autenticados.");
    }

    private void exigirAdministrador(Authentication auth) {
        if (!esAdmin(auth)) throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Solo el administrador puede consultar los pagos.");
    }
}
