package com.jugueterialuquitas.proyectofinal.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.jugueterialuquitas.proyectofinal.Model.Cliente;
import com.jugueterialuquitas.proyectofinal.Model.DetallePedido;
import com.jugueterialuquitas.proyectofinal.Model.Pedido;
import com.jugueterialuquitas.proyectofinal.Model.Producto;
import com.jugueterialuquitas.proyectofinal.Repository.ClienteRepository;
import com.jugueterialuquitas.proyectofinal.Repository.DetallePedidoRepository;
import com.jugueterialuquitas.proyectofinal.Repository.PedidoRepository;
import com.jugueterialuquitas.proyectofinal.Repository.ProductoRepository;

@Service
public class PedidoService {
    private static final String ESTADO_INICIAL = "PENDIENTE";
    private static final BigDecimal IGV = new BigDecimal("0.18");

    private final ClienteRepository clienteRepository;
    private final ProductoRepository productoRepository;
    private final PedidoRepository pedidoRepository;
    private final DetallePedidoRepository detalleRepository;

    public PedidoService(ClienteRepository clienteRepository,
            ProductoRepository productoRepository,
            PedidoRepository pedidoRepository,
            DetallePedidoRepository detalleRepository) {
        this.clienteRepository = clienteRepository;
        this.productoRepository = productoRepository;
        this.pedidoRepository = pedidoRepository;
        this.detalleRepository = detalleRepository;
    }

    // ---------- DTOs (no se devuelven entidades para no exponer datos del usuario) ----------

    public record ItemRequest(Integer idProducto, Integer cantidad) {}
    public record CrearPedidoRequest(Integer idCliente, List<ItemRequest> items) {}
    public record PedidoResumen(Integer idPedido, Integer idCliente, String cliente,
            LocalDateTime fechaPedido, String estadoPedido,
            BigDecimal subtotal, BigDecimal igv, BigDecimal total) {}
    public record DetalleView(Integer idDetalle, Integer idProducto, String producto,
            Integer cantidad, BigDecimal precioUnitario, BigDecimal subtotal) {}
    public record PedidoDetalleView(PedidoResumen pedido, List<DetalleView> detalles) {}

    // Lectura 1: el cliente autenticado consulta sus pedidos.
    @Transactional(readOnly = true)
    public List<PedidoResumen> misPedidos(Authentication auth) {
        Cliente cliente = clienteActual(auth);
        return pedidoRepository.findByCliente_IdOrderByFechaPedidoDesc(cliente.getId())
                .stream().map(this::resumen).toList();
    }

    // Lectura 2: el cliente solo consulta su historial; el administrador puede consultar cualquier cliente.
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

    // Lectura 3: pedido + cliente + detalles + productos relacionados.
    @Transactional(readOnly = true)
    public PedidoDetalleView obtener(Integer idPedido, Authentication auth) {
        Pedido pedido = buscarPedido(idPedido);
        validarAcceso(auth, pedido);
        return vista(pedido);
    }

    // Lectura 4: producto + detalles de pedido + pedidos. Es una consulta administrativa.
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

    // Escritura 1: crea pedido, detalles y descuenta stock en una única transacción.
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
            // No confiar en un idCliente enviado por un cliente: se obtiene del usuario autenticado.
            cliente = clienteActual(auth);
        }

        if (request.items() == null || request.items().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El pedido necesita al menos un producto en items.");
        }

        Pedido pedido = new Pedido();
        pedido.setCliente(cliente);
        pedido.setEstadoPedido(ESTADO_INICIAL);
        pedido = pedidoRepository.save(pedido);

        for (ItemRequest item : request.items()) {
            crearDetalle(pedido, item);
        }
        recalcularTotales(pedido);
        pedido = pedidoRepository.save(pedido);
        return vista(pedido);
    }

    // Escritura 2: agrega un producto a un pedido pendiente y actualiza stock/totales atómicamente.
    @Transactional
    public PedidoDetalleView agregarDetalle(Integer idPedido, ItemRequest item, Authentication auth) {
        Pedido pedido = buscarPedido(idPedido);
        validarAcceso(auth, pedido);
        if (!ESTADO_INICIAL.equalsIgnoreCase(pedido.getEstadoPedido())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Solo se pueden agregar productos a pedidos pendientes.");
        }
        crearDetalle(pedido, item);
        recalcularTotales(pedido);
        pedido = pedidoRepository.save(pedido);
        return vista(pedido);
    }

    private DetallePedido crearDetalle(Pedido pedido, ItemRequest item) {
        if (item == null || item.idProducto() == null || item.cantidad() == null || item.cantidad() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cada ítem necesita idProducto y una cantidad mayor que cero.");
        }
        Producto producto = productoRepository.findById(item.idProducto()).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El producto " + item.idProducto() + " no existe."));
        if (producto.getStockActual() == null || producto.getStockActual() < item.cantidad()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Stock insuficiente para '" + producto.getNombreJuguete() + "'. Disponible: "
                            + producto.getStockActual());
        }

        producto.setStockActual(producto.getStockActual() - item.cantidad());
        productoRepository.save(producto);

        DetallePedido detalle = new DetallePedido();
        detalle.setPedido(pedido);
        detalle.setProducto(producto);
        detalle.setCantidad(item.cantidad());
        detalle.setPrecioUnitario(producto.getPrecio());
        detalle.setSubtotal(producto.getPrecio()
                .multiply(BigDecimal.valueOf(item.cantidad())).setScale(2, RoundingMode.HALF_UP));
        return detalleRepository.save(detalle);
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
        if (esAdmin(auth)) {
            return;
        }
        if (!clienteActual(auth).getId().equals(pedido.getCliente().getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Ese pedido pertenece a otro cliente.");
        }
    }

    private PedidoResumen resumen(Pedido pedido) {
        Cliente cliente = pedido.getCliente();
        return new PedidoResumen(pedido.getId(), cliente.getId(),
                cliente.getNombre() + " " + cliente.getApellido(), pedido.getFechaPedido(),
                pedido.getEstadoPedido(), pedido.getSubtotal(), pedido.getIgv(), pedido.getTotal());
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
