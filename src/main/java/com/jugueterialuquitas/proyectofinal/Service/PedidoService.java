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
import com.jugueterialuquitas.proyectofinal.Model.*;
import com.jugueterialuquitas.proyectofinal.Repository.*;

@Service
public class PedidoService {
    private static final BigDecimal IGV = new BigDecimal("0.18");
    private static final String ESTADO_INICIAL = "PENDIENTE";

    private final PedidoRepository pedidoRepository;
    private final DetallePedidoRepository detalleRepository;
    private final ClienteRepository clienteRepository;
    private final ProductoRepository productoRepository;

    public PedidoService(PedidoRepository pedidoRepository, DetallePedidoRepository detalleRepository,
            ClienteRepository clienteRepository, ProductoRepository productoRepository) {
        this.pedidoRepository = pedidoRepository;
        this.detalleRepository = detalleRepository;
        this.clienteRepository = clienteRepository;
        this.productoRepository = productoRepository;
    }

    // ---------- DTOs (no se devuelven entidades para no exponer datos del usuario) ----------

    public record ItemRequest(Integer idProducto, Integer cantidad) {
    }

    public record CrearPedidoRequest(Integer idCliente, List<ItemRequest> items) {
    }

    public record DetalleView(Integer idDetalle, Integer idProducto, String nombreJuguete, Integer cantidad,
            BigDecimal precioUnitario, BigDecimal subtotal) {
    }

    public record PedidoResumen(Integer idPedido, Integer idCliente, String cliente, LocalDateTime fechaPedido,
            String estadoPedido, BigDecimal subtotal, BigDecimal igv, BigDecimal total) {
    }

    public record PedidoDetalleView(PedidoResumen pedido, List<DetalleView> detalles) {
    }

    // ---------- LECTURAS (tablas relacionadas) ----------

    /** Lectura 1: usuario autenticado -> su cliente -> sus pedidos. */
    @Transactional(readOnly = true)
    public List<PedidoResumen> misPedidos(Authentication auth) {
        Cliente c = clienteActual(auth);
        return pedidoRepository.findByCliente_IdOrderByFechaPedidoDesc(c.getId()).stream().map(this::resumen)
                .toList();
    }

    /** Lectura 2: cliente -> pedidos (el cliente solo ve los suyos; el admin ve cualquiera). */
    @Transactional(readOnly = true)
    public List<PedidoResumen> pedidosDeCliente(Integer idCliente, Authentication auth) {
        Cliente c = clienteRepository.findById(idCliente)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El cliente no existe."));
        if (!esAdmin(auth) && !clienteActual(auth).getId().equals(c.getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes ver los pedidos de otro cliente.");
        return pedidoRepository.findByCliente_IdOrderByFechaPedidoDesc(c.getId()).stream().map(this::resumen)
                .toList();
    }

    /** Lectura 3: pedido -> cliente + detalles -> productos. */
    @Transactional(readOnly = true)
    public PedidoDetalleView obtener(Integer idPedido, Authentication auth) {
        Pedido p = buscarPedido(idPedido);
        validarAcceso(auth, p);
        return vista(p);
    }

    /** Lectura 4: producto -> detalles de pedido -> pedidos (solo administrador). */
    @Transactional(readOnly = true)
    public List<PedidoResumen> pedidosConProducto(Integer idProducto, Authentication auth) {
        if (!esAdmin(auth))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el administrador puede ver esta consulta.");
        if (!productoRepository.existsById(idProducto))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El producto no existe.");
        return detalleRepository.findByProducto_IdProducto(idProducto).stream().map(DetallePedido::getPedido)
                .distinct().map(this::resumen).toList();
    }

    // ---------- ESCRITURAS (relacionan con entidades existentes) ----------

    /** Escritura 1: crea un pedido ligado a un cliente existente, con sus detalles y productos existentes. */
    @Transactional
    public PedidoDetalleView crear(CrearPedidoRequest req, Authentication auth) {
        Cliente cliente;
        if (esAdmin(auth)) {
            if (req.idCliente() == null)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indica el idCliente.");
            cliente = clienteRepository.findById(req.idCliente())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El cliente no existe."));
        } else {
            cliente = clienteActual(auth);
        }
        if (req.items() == null || req.items().isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El pedido necesita al menos un producto.");

        Pedido pedido = new Pedido();
        pedido.setCliente(cliente);
        pedido.setEstadoPedido(ESTADO_INICIAL);
        pedido = pedidoRepository.save(pedido);

        for (ItemRequest item : req.items())
            crearDetalle(pedido, item);

        recalcularTotales(pedido);
        pedido = pedidoRepository.save(pedido);
        return vista(pedido);
    }

    /** Escritura 2: agrega un detalle (producto existente) a un pedido existente que sigue pendiente. */
    @Transactional
    public PedidoDetalleView agregarDetalle(Integer idPedido, ItemRequest item, Authentication auth) {
        Pedido pedido = buscarPedido(idPedido);
        validarAcceso(auth, pedido);
        if (!ESTADO_INICIAL.equalsIgnoreCase(pedido.getEstadoPedido()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Solo se pueden agregar productos a pedidos pendientes.");
        crearDetalle(pedido, item);
        recalcularTotales(pedido);
        pedido = pedidoRepository.save(pedido);
        return vista(pedido);
    }

    // ---------- Auxiliares ----------

    private DetallePedido crearDetalle(Pedido pedido, ItemRequest item) {
        if (item == null || item.idProducto() == null || item.cantidad() == null || item.cantidad() <= 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cada ítem necesita idProducto y una cantidad mayor que cero.");
        Producto producto = productoRepository.findById(item.idProducto()).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El producto " + item.idProducto() + " no existe."));
        if (producto.getStockActual() < item.cantidad())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Stock insuficiente para '"
                    + producto.getNombreJuguete() + "'. Disponible: " + producto.getStockActual());

        producto.setStockActual(producto.getStockActual() - item.cantidad());
        productoRepository.save(producto);

        DetallePedido d = new DetallePedido();
        d.setPedido(pedido);
        d.setProducto(producto);
        d.setCantidad(item.cantidad());
        d.setPrecioUnitario(producto.getPrecio());
        d.setSubtotal(producto.getPrecio().multiply(BigDecimal.valueOf(item.cantidad())).setScale(2,
                RoundingMode.HALF_UP));
        return detalleRepository.save(d);
    }

    private void recalcularTotales(Pedido pedido) {
        BigDecimal subtotal = detalleRepository.findByPedido_Id(pedido.getId()).stream()
                .map(DetallePedido::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal igv = subtotal.multiply(IGV).setScale(2, RoundingMode.HALF_UP);
        pedido.setSubtotal(subtotal);
        pedido.setIgv(igv);
        pedido.setTotal(subtotal.add(igv));
    }

    private Pedido buscarPedido(Integer id) {
        return pedidoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El pedido no existe."));
    }

    private boolean esAdmin(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMINISTRADOR"));
    }

    private Cliente clienteActual(Authentication auth) {
        return clienteRepository.findByUsuario_CorreoElectronico(auth.getName()).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Tu usuario no tiene un cliente asociado."));
    }

    private void validarAcceso(Authentication auth, Pedido pedido) {
        if (esAdmin(auth))
            return;
        if (!clienteActual(auth).getId().equals(pedido.getCliente().getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Ese pedido pertenece a otro cliente.");
    }

    private PedidoResumen resumen(Pedido p) {
        Cliente c = p.getCliente();
        return new PedidoResumen(p.getId(), c.getId(), c.getNombre() + " " + c.getApellido(), p.getFechaPedido(),
                p.getEstadoPedido(), p.getSubtotal(), p.getIgv(), p.getTotal());
    }

    private PedidoDetalleView vista(Pedido p) {
        List<DetalleView> detalles = detalleRepository.findByPedido_Id(p.getId()).stream()
                .map(d -> new DetalleView(d.getId(), d.getProducto().getIdProducto(),
                        d.getProducto().getNombreJuguete(), d.getCantidad(), d.getPrecioUnitario(), d.getSubtotal()))
                .toList();
        return new PedidoDetalleView(resumen(p), detalles);
    }
}