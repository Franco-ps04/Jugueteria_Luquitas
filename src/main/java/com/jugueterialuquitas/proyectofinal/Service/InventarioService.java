package com.jugueterialuquitas.proyectofinal.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.jugueterialuquitas.proyectofinal.Model.Administrador;
import com.jugueterialuquitas.proyectofinal.Model.DetalleMovimiento;
import com.jugueterialuquitas.proyectofinal.Model.MovimientoInventario;
import com.jugueterialuquitas.proyectofinal.Model.Producto;
import com.jugueterialuquitas.proyectofinal.Repository.AdministradorRepository;
import com.jugueterialuquitas.proyectofinal.Repository.DetalleMovimientoRepository;
import com.jugueterialuquitas.proyectofinal.Repository.MovimientoInventarioRepository;
import com.jugueterialuquitas.proyectofinal.Repository.ProductoRepository;

@Service
public class InventarioService {

    private static final String ENTRADA = "ENTRADA";
    private static final String SALIDA = "SALIDA";
    private static final String AJUSTE = "AJUSTE";

    private final ProductoRepository productoRepository;
    private final MovimientoInventarioRepository movimientoRepository;
    private final DetalleMovimientoRepository detalleRepository;
    private final AdministradorRepository administradorRepository;

    public InventarioService(
            ProductoRepository productoRepository,
            MovimientoInventarioRepository movimientoRepository,
            DetalleMovimientoRepository detalleRepository,
            AdministradorRepository administradorRepository) {
        this.productoRepository = productoRepository;
        this.movimientoRepository = movimientoRepository;
        this.detalleRepository = detalleRepository;
        this.administradorRepository = administradorRepository;
    }

    // DTOs de entrada y salida: el API no expone entidades JPA directamente.
    public record ItemEntradaRequest(Integer idProducto, Integer cantidad) {}

    public record RegistrarEntradaRequest(
            String motivo,
            String observacion,
            List<ItemEntradaRequest> items) {}

    public record RegistrarAjusteRequest(
            Integer idProducto,
            Integer cantidad,
            String sentido,
            String motivo,
            String observacion) {}

    public record ProductoInventarioView(
            Integer idProducto,
            String nombreJuguete,
            String nombreCategoria,
            BigDecimal precio,
            Integer stockActual,
            String imagenUrl) {}

    public record DetalleMovimientoView(
            Integer idDetalleMovimiento,
            Integer idProducto,
            String nombreProducto,
            Integer cantidad,
            Integer stockAnterior,
            Integer stockPosterior,
            Integer variacion) {}

    public record MovimientoView(
            Integer idMovimiento,
            LocalDateTime fechaMovimiento,
            String tipoMovimiento,
            String motivo,
            String observacion,
            Integer idAdministrador,
            String responsable,
            Integer idPedido,
            List<DetalleMovimientoView> detalles) {}

    @Transactional(readOnly = true)
    public List<ProductoInventarioView> listarInventario() {
        return productoRepository.findAllByOrderByNombreJugueteAsc().stream()
                .map(producto -> new ProductoInventarioView(
                        producto.getIdProducto(),
                        producto.getNombreJuguete(),
                        producto.getCategoria().getNombreCategoria(),
                        producto.getPrecio(),
                        producto.getStockActual(),
                        producto.getImagenUrl()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MovimientoView> listarMovimientos(
            String tipoMovimiento,
            Integer idProducto,
            LocalDateTime fechaDesde,
            LocalDateTime fechaHasta) {

        String tipo = normalizarFiltroTipo(tipoMovimiento);
        if (idProducto != null && !productoRepository.existsById(idProducto)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El producto seleccionado no existe.");
        }
        if (fechaDesde != null && fechaHasta != null && fechaDesde.isAfter(fechaHasta)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La fecha inicial no puede ser posterior a la fecha final.");
        }

        return movimientoRepository.buscarConFiltros(tipo, idProducto, fechaDesde, fechaHasta)
                .stream().map(this::convertirMovimiento).toList();
    }

    @Transactional(readOnly = true)
    public MovimientoView obtenerMovimiento(Integer idMovimiento) {
        MovimientoInventario movimiento = movimientoRepository.findById(idMovimiento)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El movimiento solicitado no existe."));
        return convertirMovimiento(movimiento);
    }

    @Transactional
    public MovimientoView registrarEntrada(RegistrarEntradaRequest request, Authentication auth) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Los datos de la entrada son obligatorios.");
        }
        validarMotivoYObservacion(request.motivo(), request.observacion());
        if (request.items() == null || request.items().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Agrega al menos un producto para registrar la entrada.");
        }

        List<Integer> idsProductos = new java.util.ArrayList<>();
        for (ItemEntradaRequest item : request.items()) {
            if (item == null || item.idProducto() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Todas las filas deben tener un producto seleccionado.");
            }
            validarCantidad(item.cantidad());
            idsProductos.add(item.idProducto());
        }
        validarProductosSinDuplicados(idsProductos);
        Administrador administrador = administradorActual(auth);

        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.setTipoMovimiento(ENTRADA);
        movimiento.setMotivo(request.motivo().trim());
        movimiento.setObservacion(normalizarObservacion(request.observacion()));
        movimiento.setAdministrador(administrador);
        MovimientoInventario movimientoGuardado = movimientoRepository.save(movimiento);

        List<DetalleMovimiento> detalles = request.items().stream()
                .map(item -> crearDetalleEntrada(movimientoGuardado, item))
                .toList();
        detalleRepository.saveAll(detalles);

        return convertirMovimiento(movimientoGuardado);
    }

    @Transactional
    public MovimientoView registrarAjuste(RegistrarAjusteRequest request, Authentication auth) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del ajuste son obligatorios.");
        }
        validarMotivoYObservacion(request.motivo(), request.observacion());
        validarCantidad(request.cantidad());
        if (request.idProducto() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona un producto.");
        }

        String sentido = request.sentido() == null ? "" : request.sentido().trim().toUpperCase();
        if (!"INCREMENTO".equals(sentido) && !"DISMINUCION".equals(sentido)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El ajuste debe ser de tipo INCREMENTO o DISMINUCION.");
        }

        Administrador administrador = administradorActual(auth);
        Producto producto = buscarProductoBloqueado(request.idProducto());
        int stockAnterior = producto.getStockActual() == null ? 0 : producto.getStockActual();
        int stockPosterior = calcularNuevoStock(stockAnterior, request.cantidad(), sentido.equals("INCREMENTO"));

        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.setTipoMovimiento(AJUSTE);
        movimiento.setMotivo(request.motivo().trim());
        movimiento.setObservacion(normalizarObservacion(request.observacion()));
        movimiento.setAdministrador(administrador);
        MovimientoInventario movimientoGuardado = movimientoRepository.save(movimiento);

        producto.setStockActual(stockPosterior);
        productoRepository.save(producto);

        DetalleMovimiento detalle = crearDetalle(movimientoGuardado, producto, request.cantidad(),
                stockAnterior, stockPosterior);
        detalleRepository.save(detalle);

        return convertirMovimiento(movimientoGuardado);
    }

    private DetalleMovimiento crearDetalleEntrada(MovimientoInventario movimiento, ItemEntradaRequest item) {
        if (item == null || item.idProducto() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cada fila de entrada debe tener un producto seleccionado.");
        }
        validarCantidad(item.cantidad());

        Producto producto = buscarProductoBloqueado(item.idProducto());
        int stockAnterior = producto.getStockActual() == null ? 0 : producto.getStockActual();
        int stockPosterior = calcularNuevoStock(stockAnterior, item.cantidad(), true);

        producto.setStockActual(stockPosterior);
        productoRepository.save(producto);

        return crearDetalle(movimiento, producto, item.cantidad(), stockAnterior, stockPosterior);
    }

    private DetalleMovimiento crearDetalle(
            MovimientoInventario movimiento,
            Producto producto,
            int cantidad,
            int stockAnterior,
            int stockPosterior) {
        DetalleMovimiento detalle = new DetalleMovimiento();
        detalle.setMovimiento(movimiento);
        detalle.setProducto(producto);
        detalle.setCantidad(cantidad);
        detalle.setStockAnterior(stockAnterior);
        detalle.setStockPosterior(stockPosterior);
        return detalle;
    }

    private int calcularNuevoStock(int stockAnterior, int cantidad, boolean incrementar) {
        try {
            int nuevoStock = incrementar ? Math.addExact(stockAnterior, cantidad) : stockAnterior - cantidad;
            if (nuevoStock < 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "El ajuste no puede dejar el inventario con stock negativo.");
            }
            return nuevoStock;
        } catch (ArithmeticException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La cantidad supera el límite permitido para el inventario.");
        }
    }

    private Producto buscarProductoBloqueado(Integer idProducto) {
        return productoRepository.findByIdForUpdate(idProducto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El producto " + idProducto + " no existe."));
    }

    private void validarCantidad(Integer cantidad) {
        if (cantidad == null || cantidad <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La cantidad debe ser un número entero mayor que cero.");
        }
    }

    private void validarMotivoYObservacion(String motivo, String observacion) {
        if (motivo == null || motivo.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El motivo es obligatorio.");
        }
        if (motivo.trim().length() > 150) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El motivo admite hasta 150 caracteres.");
        }
        if (observacion != null && observacion.trim().length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La observación admite hasta 255 caracteres.");
        }
    }

    private void validarProductosSinDuplicados(List<Integer> ids) {
        Set<Integer> unicos = new HashSet<>();
        for (Integer id : ids) {
            if (id == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Todas las filas deben tener un producto seleccionado.");
            }
            if (!unicos.add(id)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "No repitas un producto en la misma entrada. Consolida las cantidades en una sola fila.");
            }
        }
    }

    private Administrador administradorActual(Authentication auth) {
        if (auth == null || auth.getName() == null || auth.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión.");
        }
        return administradorRepository.findByUsuario_CorreoElectronico(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "El usuario autenticado no tiene un perfil de administrador asociado."));
    }

    private String normalizarFiltroTipo(String tipoMovimiento) {
        if (tipoMovimiento == null || tipoMovimiento.isBlank() || "TODOS".equalsIgnoreCase(tipoMovimiento)) {
            return null;
        }
        String tipo = tipoMovimiento.trim().toUpperCase();
        if (!ENTRADA.equals(tipo) && !SALIDA.equals(tipo) && !AJUSTE.equals(tipo)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El tipo de movimiento no es válido.");
        }
        return tipo;
    }

    private String normalizarObservacion(String observacion) {
        return observacion == null || observacion.isBlank() ? null : observacion.trim();
    }

    private MovimientoView convertirMovimiento(MovimientoInventario movimiento) {
        List<DetalleMovimientoView> detalles = detalleRepository
                .findByMovimiento_IdOrderByIdAsc(movimiento.getId()).stream()
                .map(detalle -> new DetalleMovimientoView(
                        detalle.getId(),
                        detalle.getProducto().getIdProducto(),
                        detalle.getProducto().getNombreJuguete(),
                        detalle.getCantidad(),
                        detalle.getStockAnterior(),
                        detalle.getStockPosterior(),
                        detalle.getStockPosterior() - detalle.getStockAnterior()))
                .toList();

        Administrador administrador = movimiento.getAdministrador();
        String responsable = administrador == null
                ? "Sistema"
                : (administrador.getNombre() + " " + administrador.getApellido()).trim();

        return new MovimientoView(
                movimiento.getId(),
                movimiento.getFechaMovimiento(),
                movimiento.getTipoMovimiento(),
                movimiento.getMotivo(),
                movimiento.getObservacion(),
                administrador == null ? null : administrador.getId(),
                responsable,
                movimiento.getPedido() == null ? null : movimiento.getPedido().getId(),
                detalles);
    }
}
