package com.jugueterialuquitas.proyectofinal.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.jugueterialuquitas.proyectofinal.Model.Administrador;
import com.jugueterialuquitas.proyectofinal.Model.Cliente;
import com.jugueterialuquitas.proyectofinal.Model.DetalleMovimiento;
import com.jugueterialuquitas.proyectofinal.Model.DetallePedido;
import com.jugueterialuquitas.proyectofinal.Model.MovimientoInventario;
import com.jugueterialuquitas.proyectofinal.Model.Pedido;
import com.jugueterialuquitas.proyectofinal.Model.Pago;
/* import com.jugueterialuquitas.proyectofinal.Model.Comprobante; */
import com.jugueterialuquitas.proyectofinal.Model.Producto;
import com.jugueterialuquitas.proyectofinal.Repository.AdministradorRepository;
import com.jugueterialuquitas.proyectofinal.Repository.ClienteRepository;
import com.jugueterialuquitas.proyectofinal.Repository.DetalleMovimientoRepository;
import com.jugueterialuquitas.proyectofinal.Repository.DetallePedidoRepository;
import com.jugueterialuquitas.proyectofinal.Repository.MovimientoInventarioRepository;
import com.jugueterialuquitas.proyectofinal.Repository.PedidoRepository;
import com.jugueterialuquitas.proyectofinal.Repository.ProductoRepository;
import com.jugueterialuquitas.proyectofinal.Repository.PagoRepository;
import com.jugueterialuquitas.proyectofinal.Repository.ComprobanteRepository;

@Service
public class PedidoService {
    private static final String ESTADO_INICIAL = "PENDIENTE";
    private static final BigDecimal IGV = new BigDecimal("0.18");

    private final AdministradorRepository administradorRepository;
    private final ClienteRepository clienteRepository;
    private final ProductoRepository productoRepository;
    private final PedidoRepository pedidoRepository;
    private final DetallePedidoRepository detalleRepository;
    private final MovimientoInventarioRepository movimientoRepository;
    private final DetalleMovimientoRepository detalleMovimientoRepository;
    private final PagoRepository pagoRepository;
    private final ComprobanteRepository comprobanteRepository;

    public PedidoService(
            AdministradorRepository administradorRepository,
            ClienteRepository clienteRepository,
            ProductoRepository productoRepository,
            PedidoRepository pedidoRepository,
            DetallePedidoRepository detalleRepository,
            MovimientoInventarioRepository movimientoRepository,
            DetalleMovimientoRepository detalleMovimientoRepository,
            PagoRepository pagoRepository,
            ComprobanteRepository comprobanteRepository) {
        this.administradorRepository = administradorRepository;
        this.clienteRepository = clienteRepository;
        this.productoRepository = productoRepository;
        this.pedidoRepository = pedidoRepository;
        this.detalleRepository = detalleRepository;
        this.movimientoRepository = movimientoRepository;
        this.detalleMovimientoRepository = detalleMovimientoRepository;
        this.pagoRepository = pagoRepository;
        this.comprobanteRepository = comprobanteRepository;
    }

    public record ItemRequest(Integer idProducto, Integer cantidad) {}
    public record CrearPedidoRequest(Integer idCliente, List<ItemRequest> items, String tipoComprobante,
            String modalidadEntrega) {
        public CrearPedidoRequest(Integer idCliente, List<ItemRequest> items, String tipoComprobante) {
            this(idCliente, items, tipoComprobante, "RECOJO_TIENDA");
        }
        public CrearPedidoRequest(Integer idCliente, List<ItemRequest> items) {
            this(idCliente, items, "BOLETA", "RECOJO_TIENDA");
        }
    }
    public record EstadoPedidoRequest(String estadoPedido) {}
    public record ConfirmarRetiroRequest(Integer numeroPedido, String documentoPresentado) {}
    public record PedidoResumen(Integer idPedido, Integer idCliente, String cliente,
            LocalDateTime fechaPedido, String estadoPedido,
            BigDecimal subtotal, BigDecimal igv, BigDecimal total,
            String modalidadEntrega, LocalDateTime fechaListoRecojo, LocalDateTime fechaEntrega) {}
    public record DetalleView(Integer idDetalle, Integer idProducto, String producto,
            Integer cantidad, BigDecimal precioUnitario, BigDecimal subtotal) {}
    public record PedidoDetalleView(PedidoResumen pedido, List<DetalleView> detalles) {}

    @Transactional(readOnly = true)
    public List<PedidoResumen> misPedidos(Authentication auth) {
        Cliente cliente = clienteActual(auth);
        return pedidoRepository.findByCliente_IdOrderByFechaPedidoDesc(cliente.getId())
                .stream().map(this::resumen).toList();
    }

    @Transactional(readOnly = true)
    public List<PedidoResumen> pedidosDeCliente(Integer idCliente, Authentication auth) {
        Cliente cliente = clienteRepository.findById(idCliente)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El cliente no existe."));
        if (!esAdmin(auth) && !clienteActual(auth).getId().equals(cliente.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No puedes consultar los pedidos de otro cliente.");
        }
        return pedidoRepository.findByCliente_IdOrderByFechaPedidoDesc(cliente.getId())
                .stream().map(this::resumen).toList();
    }

    /** Lista todos los pedidos para la vista administrativa. */
    @Transactional(readOnly = true)
    public List<PedidoResumen> listarTodosParaAdmin(Authentication auth) {
        exigirAdministrador(auth);
        return pedidoRepository.findAllByOrderByFechaPedidoDesc()
                .stream().map(this::resumen).toList();
    }

    /** La sección de ventas incluye únicamente pedidos completados con pago aprobado. */
    @Transactional(readOnly = true)
    public List<PedidoResumen> listarVentas(Authentication auth) {
        exigirAdministrador(auth);
        return pedidoRepository.findByEstadoPedidoIgnoreCaseOrderByFechaPedidoDesc("COMPLETADO")
                .stream()
                .filter(pedido -> pagoRepository.findByPedido_Id(pedido.getId())
                        .map(pago -> "APROBADO".equals(pago.getEstadoPago())).orElse(false))
                .map(this::resumen).toList();
    }

    /**
     * Actualiza el estado siguiendo las transiciones permitidas.
     * Si se cancela un pedido reservado, devuelve el stock y registra una ENTRADA
     * en el Kardex dentro de la misma transacción. Una repetición no duplica la devolución.
     */
    @Transactional
    public PedidoDetalleView actualizarEstado(Integer idPedido, EstadoPedidoRequest request, Authentication auth) {
        exigirAdministrador(auth);
        if (request == null || request.estadoPedido() == null || request.estadoPedido().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona el nuevo estado del pedido.");
        }

        String nuevoEstado = request.estadoPedido().trim().toUpperCase();
        if (!List.of("PENDIENTE", "PROCESANDO", "LISTO_PARA_RECOJO", "COMPLETADO", "CANCELADO").contains(nuevoEstado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El estado solicitado no es válido. La entrega se confirma mediante la verificación del pedido y documento.");
        }

        Pedido pedido = pedidoRepository.findByIdForUpdate(idPedido)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El pedido no existe."));
        String estadoActual = pedido.getEstadoPedido() == null ? "" : pedido.getEstadoPedido().trim().toUpperCase();

        // Operación idempotente: repetir el estado actual no vuelve a modificar stock.
        if (estadoActual.equals(nuevoEstado)) {
            return vista(pedido);
        }

        boolean transicionPermitida =
                ("PENDIENTE".equals(estadoActual) && ("PROCESANDO".equals(nuevoEstado) || "CANCELADO".equals(nuevoEstado))) ||
                ("PROCESANDO".equals(estadoActual) && ("LISTO_PARA_RECOJO".equals(nuevoEstado) || "CANCELADO".equals(nuevoEstado))) ||
                ("LISTO_PARA_RECOJO".equals(estadoActual) && "CANCELADO".equals(nuevoEstado));

        if (!transicionPermitida) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se permite cambiar el pedido de " + estadoActual + " a " + nuevoEstado + ".");
        }

        if ("PROCESANDO".equals(nuevoEstado) || "LISTO_PARA_RECOJO".equals(nuevoEstado)) {
            validarPagoParaPreparacion(pedido);
        }
        if ("LISTO_PARA_RECOJO".equals(nuevoEstado)) {
            pedido.setFechaListoRecojo(LocalDateTime.now());
        }

        if ("CANCELADO".equals(nuevoEstado)) {
            restaurarExistenciasPorCancelacion(pedido, auth,
                    "Devolución por cancelación del pedido #" + pedido.getId(),
                    "Reversión de existencias reservadas por el pedido cancelado.");
            anularPagoYComprobante(pedido);
        }

        pedido.setEstadoPedido(nuevoEstado);
        pedido = pedidoRepository.save(pedido);
        return vista(pedido);
    }

    /** Confirma la entrega física únicamente después de validar el número de pedido y el documento del cliente. */
    @Transactional
    public PedidoDetalleView confirmarRetiro(Integer idPedido, ConfirmarRetiroRequest request, Authentication auth) {
        exigirAdministrador(auth);
        if (request == null || request.numeroPedido() == null || request.documentoPresentado() == null
                || request.documentoPresentado().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ingresa el número de pedido y el documento presentado por el cliente.");
        }

        Pedido pedido = pedidoRepository.findByIdForUpdate(idPedido)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El pedido no existe."));
        if (!"LISTO_PARA_RECOJO".equalsIgnoreCase(pedido.getEstadoPedido())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El pedido debe estar LISTO_PARA_RECOJO antes de confirmar la entrega.");
        }
        if (!pedido.getId().equals(request.numeroPedido())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El número de pedido presentado no coincide.");
        }
        String documentoIngresado = request.documentoPresentado().trim();
        if (!documentoIngresado.matches("\\d{8,20}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El documento presentado debe contener entre 8 y 20 dígitos.");
        }
        String documentoRegistrado = pedido.getCliente().getNumeroDocumento() == null
                ? "" : pedido.getCliente().getNumeroDocumento().trim();
        if (!documentoRegistrado.equals(documentoIngresado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El documento presentado no coincide con el registrado por el cliente.");
        }

        exigirPagoAprobado(pedido);
        pedido.setEstadoPedido("COMPLETADO");
        pedido.setFechaEntrega(LocalDateTime.now());
        return vista(pedidoRepository.save(pedido));
    }

    @Transactional(readOnly = true)
    public PedidoDetalleView obtener(Integer idPedido, Authentication auth) {
        Pedido pedido = buscarPedido(idPedido);
        validarAcceso(auth, pedido);
        return vista(pedido);
    }

    @Transactional(readOnly = true)
    public List<PedidoResumen> pedidosConProducto(Integer idProducto, Authentication auth) {
        if (!esAdmin(auth)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Solo el administrador puede realizar esta consulta.");
        }
        if (!productoRepository.existsById(idProducto)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El producto no existe.");
        }
        return detalleRepository.findByProducto_IdProducto(idProducto).stream()
                .map(DetallePedido::getPedido).distinct().map(this::resumen).toList();
    }

    /**
     * Crea el pedido, sus detalles, reserva las existencias y registra una salida
     * en el Kardex dentro de una sola transacción.
     */
    @Transactional
    public PedidoDetalleView crear(CrearPedidoRequest request, Authentication auth) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El cuerpo JSON es obligatorio.");
        }

        Cliente cliente;
        if (esAdmin(auth)) {
            if (request.idCliente() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "El administrador debe indicar idCliente.");
            }
            cliente = clienteRepository.findById(request.idCliente())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El cliente no existe."));
        } else {
            cliente = clienteActual(auth);
        }

        if (request.items() == null || request.items().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El pedido necesita al menos un producto en items.");
        }

        // Validar comprobante y modalidad antes de crear el pedido y reservar existencias.
        validarTipoComprobanteSolicitado(cliente, request.tipoComprobante());
        String modalidad = request.modalidadEntrega() == null || request.modalidadEntrega().isBlank()
                ? "RECOJO_TIENDA" : request.modalidadEntrega().trim().toUpperCase();
        if (!"RECOJO_TIENDA".equals(modalidad)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La modalidad disponible actualmente es RECOJO_TIENDA.");
        }

        Pedido pedido = new Pedido();
        pedido.setCliente(cliente);
        pedido.setEstadoPedido(ESTADO_INICIAL);
        pedido.setModalidadEntrega(modalidad);
        pedido = pedidoRepository.save(pedido);

        List<DetalleMovimiento> detallesSalida = new ArrayList<>();
        for (ItemRequest item : request.items()) {
            crearDetalle(pedido, item, detallesSalida);
        }
        registrarSalidaPorPedido(pedido, detallesSalida);

        recalcularTotales(pedido);
        pedido = pedidoRepository.save(pedido);
        return vista(pedido);
    }

    /** Agrega un detalle a un pedido pendiente y registra su salida correspondiente. */
    @Transactional
    public PedidoDetalleView agregarDetalle(Integer idPedido, ItemRequest item, Authentication auth) {
        Pedido pedido = pedidoRepository.findByIdForUpdate(idPedido)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El pedido no existe."));
        validarAcceso(auth, pedido);
        if (!ESTADO_INICIAL.equalsIgnoreCase(pedido.getEstadoPedido())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Solo se pueden agregar productos a pedidos pendientes.");
        }

        List<DetalleMovimiento> detallesSalida = new ArrayList<>();
        crearDetalle(pedido, item, detallesSalida);
        registrarSalidaPorPedido(pedido, detallesSalida);

        recalcularTotales(pedido);
        pedido = pedidoRepository.save(pedido);
        return vista(pedido);
    }

    private DetallePedido crearDetalle(Pedido pedido, ItemRequest item,
            List<DetalleMovimiento> detallesSalida) {
        if (item == null || item.idProducto() == null || item.cantidad() == null || item.cantidad() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cada ítem necesita idProducto y una cantidad mayor que cero.");
        }

        // El bloqueo evita que dos pedidos reserven simultáneamente las mismas unidades.
        Producto producto = productoRepository.findByIdForUpdate(item.idProducto()).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El producto " + item.idProducto() + " no existe."));
        int stockAnterior = producto.getStockActual() == null ? 0 : producto.getStockActual();
        if (stockAnterior < item.cantidad()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Stock insuficiente para '" + producto.getNombreJuguete() + "'. Disponible: "
                            + stockAnterior);
        }

        int stockPosterior = stockAnterior - item.cantidad();
        producto.setStockActual(stockPosterior);
        productoRepository.save(producto);

        DetallePedido detalle = new DetallePedido();
        detalle.setPedido(pedido);
        detalle.setProducto(producto);
        detalle.setCantidad(item.cantidad());
        detalle.setPrecioUnitario(producto.getPrecio());
        detalle.setSubtotal(producto.getPrecio()
                .multiply(BigDecimal.valueOf(item.cantidad())).setScale(2, RoundingMode.HALF_UP));
        DetallePedido detalleGuardado = detalleRepository.save(detalle);

        DetalleMovimiento detalleMovimiento = new DetalleMovimiento();
        detalleMovimiento.setProducto(producto);
        detalleMovimiento.setCantidad(item.cantidad());
        detalleMovimiento.setStockAnterior(stockAnterior);
        detalleMovimiento.setStockPosterior(stockPosterior);
        detallesSalida.add(detalleMovimiento);

        return detalleGuardado;
    }

    private void registrarSalidaPorPedido(Pedido pedido, List<DetalleMovimiento> detalles) {
        if (detalles.isEmpty()) return;

        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.setTipoMovimiento("SALIDA");
        movimiento.setMotivo("Reserva de stock por pedido #" + pedido.getId());
        movimiento.setObservacion("Salida automática al reservar existencias para el pedido.");
        movimiento.setPedido(pedido);
        // Administrador nulo identifica que el movimiento fue generado automáticamente por el sistema.
        MovimientoInventario movimientoGuardado = movimientoRepository.save(movimiento);

        detalles.forEach(detalle -> detalle.setMovimiento(movimientoGuardado));
        detalleMovimientoRepository.saveAll(detalles);
    }

    private void restaurarExistenciasPorCancelacion(Pedido pedido, Authentication auth,
            String motivo, String observacion) {
        List<DetallePedido> detallesPedido = detalleRepository.findByPedido_Id(pedido.getId());
        if (detallesPedido.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede cancelar el pedido porque no tiene detalles de productos.");
        }

        Administrador administrador = null;
        if (auth != null && esAdmin(auth)) {
            administrador = administradorRepository.findByUsuario_CorreoElectronico(auth.getName())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                            "No se encontró el perfil de administrador para registrar la devolución."));
        }

        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.setTipoMovimiento("ENTRADA");
        movimiento.setMotivo(motivo);
        movimiento.setObservacion(observacion);
        movimiento.setAdministrador(administrador);
        movimiento.setPedido(pedido);
        MovimientoInventario movimientoGuardado = movimientoRepository.save(movimiento);

        List<DetalleMovimiento> detallesDevolucion = new ArrayList<>();
        for (DetallePedido detallePedido : detallesPedido) {
            Integer idProducto = detallePedido.getProducto().getIdProducto();
            Producto producto = productoRepository.findByIdForUpdate(idProducto)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                            "No se encontró un producto del pedido para devolver sus existencias."));
            int cantidad = detallePedido.getCantidad() == null ? 0 : detallePedido.getCantidad();
            if (cantidad <= 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "El pedido contiene una cantidad inválida y no se puede devolver al inventario.");
            }

            int stockAnterior = producto.getStockActual() == null ? 0 : producto.getStockActual();
            int stockPosterior;
            try {
                stockPosterior = Math.addExact(stockAnterior, cantidad);
            } catch (ArithmeticException ex) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "La devolución excede el límite de existencias permitido.");
            }

            producto.setStockActual(stockPosterior);
            productoRepository.save(producto);

            DetalleMovimiento detalleMovimiento = new DetalleMovimiento();
            detalleMovimiento.setMovimiento(movimientoGuardado);
            detalleMovimiento.setProducto(producto);
            detalleMovimiento.setCantidad(cantidad);
            detalleMovimiento.setStockAnterior(stockAnterior);
            detalleMovimiento.setStockPosterior(stockPosterior);
            detallesDevolucion.add(detalleMovimiento);
        }

        detalleMovimientoRepository.saveAll(detallesDevolucion);
    }


    /**
     * Cancela automáticamente un pedido cuando la simulación Yape/Plin es rechazada.
     * La devolución se registra como movimiento generado por el sistema (sin administrador).
     */
    @Transactional
    public void cancelarPorRechazoPago(Integer idPedido, Authentication auth) {
        Pedido pedido = pedidoRepository.findByIdForUpdate(idPedido)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El pedido no existe."));
        validarAcceso(auth, pedido);
        if ("CANCELADO".equalsIgnoreCase(pedido.getEstadoPedido())) return;
        if (!"PENDIENTE".equalsIgnoreCase(pedido.getEstadoPedido())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El pedido ya no está pendiente y no puede cancelarse por el rechazo del pago.");
        }
        restaurarExistenciasPorCancelacion(pedido, null,
                "Devolución por rechazo de pago del pedido #" + pedido.getId(),
                "Reversión automática generada por el sistema al rechazarse el pago simulado.");
        pedido.setEstadoPedido("CANCELADO");
        pedidoRepository.save(pedido);
    }

    private void validarTipoComprobanteSolicitado(Cliente cliente, String tipoSolicitado) {
        String tipo = tipoSolicitado == null || tipoSolicitado.isBlank()
                ? "BOLETA" : tipoSolicitado.trim().toUpperCase();
        if (!List.of("BOLETA", "FACTURA").contains(tipo)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El tipo de comprobante solicitado no es válido.");
        }
        if ("FACTURA".equals(tipo)) {
            String documento = cliente.getTipoDocumento() == null
                    ? "" : cliente.getTipoDocumento().getAbreviatura();
            if (!"RUC10".equals(documento) && !"RUC20".equals(documento)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La factura está disponible únicamente para clientes registrados con RUC.");
            }
        }
    }

    private void validarPagoParaPreparacion(Pedido pedido) {
        Pago pago = pagoRepository.findByPedido_Id(pedido.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                        "El pedido no puede prepararse porque todavía no tiene un método de pago registrado."));
        boolean efectivoPendiente = "EFECTIVO".equals(pago.getMetodoPago())
                && "PENDIENTE".equals(pago.getEstadoPago());
        if (!"APROBADO".equals(pago.getEstadoPago()) && !efectivoPendiente) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Yape y Plin deben estar aprobados antes de preparar el pedido. El efectivo puede confirmarse al llegar para el recojo.");
        }
    }

    private void exigirPagoAprobado(Pedido pedido) {
        Pago pago = pagoRepository.findByPedido_Id(pedido.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                        "El pedido no puede entregarse porque todavía no tiene un pago registrado."));
        if (!"APROBADO".equals(pago.getEstadoPago())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El pago debe estar aprobado antes de entregar el pedido.");
        }
    }

    private void anularPagoYComprobante(Pedido pedido) {
        pagoRepository.findByPedidoIdForUpdate(pedido.getId()).ifPresent(pago -> {
            if (!"RECHAZADO".equals(pago.getEstadoPago()) && !"ANULADO".equals(pago.getEstadoPago())) {
                pago.setEstadoPago("ANULADO");
                // No se altera fechaConfirmacion: una anulación no equivale a recibir o aprobar el pago.
                pagoRepository.save(pago);
            }
        });
        comprobanteRepository.findByPedido_Id(pedido.getId()).ifPresent(comprobante -> {
            comprobante.setEstadoComprobante("ANULADO");
            comprobanteRepository.save(comprobante);
        });
    }

    private void exigirAdministrador(Authentication auth) {
        if (!esAdmin(auth)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Solo el administrador puede gestionar todos los pedidos y las ventas.");
        }
    }

    private void recalcularTotales(Pedido pedido) {
        BigDecimal subtotal = detalleRepository.findByPedido_Id(pedido.getId()).stream()
                .map(DetallePedido::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal igv = subtotal.multiply(IGV).setScale(2, RoundingMode.HALF_UP);
        pedido.setSubtotal(subtotal);
        pedido.setIgv(igv);
        pedido.setTotal(subtotal.add(igv).setScale(2, RoundingMode.HALF_UP));
    }

    private Pedido buscarPedido(Integer id) {
        return pedidoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El pedido no existe."));
    }

    private boolean esAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMINISTRADOR"));
    }

    private Cliente clienteActual(Authentication auth) {
        if (auth == null || auth.getName() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión.");
        }
        return clienteRepository.findByUsuario_CorreoElectronico(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Tu usuario no tiene un cliente asociado."));
    }

    private void validarAcceso(Authentication auth, Pedido pedido) {
        if (esAdmin(auth)) return;
        if (!clienteActual(auth).getId().equals(pedido.getCliente().getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Ese pedido pertenece a otro cliente.");
        }
    }

    private PedidoResumen resumen(Pedido pedido) {
        Cliente cliente = pedido.getCliente();
        return new PedidoResumen(pedido.getId(), cliente.getId(),
                cliente.getNombre() + " " + cliente.getApellido(), pedido.getFechaPedido(),
                pedido.getEstadoPedido(), pedido.getSubtotal(), pedido.getIgv(), pedido.getTotal(),
                pedido.getModalidadEntrega(), pedido.getFechaListoRecojo(), pedido.getFechaEntrega());
    }

    private PedidoDetalleView vista(Pedido pedido) {
        List<DetalleView> detalles = detalleRepository.findByPedido_Id(pedido.getId()).stream()
                .map(detalle -> new DetalleView(detalle.getId(), detalle.getProducto().getIdProducto(),
                        detalle.getProducto().getNombreJuguete(), detalle.getCantidad(),
                        detalle.getPrecioUnitario(), detalle.getSubtotal()))
                .toList();
        return new PedidoDetalleView(resumen(pedido), detalles);
    }
}
