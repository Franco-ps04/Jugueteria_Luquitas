CREATE DATABASE IF NOT EXISTS juguetes_luquitas;
USE juguetes_luquitas;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS t_pago, t_comprobante, t_contacto, t_detalle_movimiento, t_movimiento_inventario, t_detalle_pedido, t_pedido, t_detalle_carrito, t_carrito, t_producto, t_categoria, t_administrador, t_cliente, t_tipo_documento, t_usuario;
SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE t_usuario (
  id_usuario INT AUTO_INCREMENT PRIMARY KEY,
  correo_electronico VARCHAR(150) NOT NULL UNIQUE,
  contrasena VARCHAR(255) NOT NULL,
  rol VARCHAR(20) NOT NULL,
  fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE t_tipo_documento (
  id_tipo_documento INT AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(80) NOT NULL UNIQUE,
  abreviatura VARCHAR(10) NOT NULL UNIQUE,
  longitud_min INT NOT NULL,
  longitud_max INT NOT NULL,
  activo BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE t_cliente (
  id_cliente INT AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(100) NOT NULL,
  apellido VARCHAR(100) NOT NULL,
  numero_documento VARCHAR(20) NOT NULL,
  id_tipo_documento INT NOT NULL,
  telefono VARCHAR(20) NULL,
  id_usuario INT NOT NULL UNIQUE,
  CONSTRAINT fk_cliente_tipo_documento FOREIGN KEY (id_tipo_documento) REFERENCES t_tipo_documento(id_tipo_documento) ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_cliente_usuario FOREIGN KEY (id_usuario) REFERENCES t_usuario(id_usuario) ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE t_administrador (
  id_administrador INT AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(100) NOT NULL,
  apellido VARCHAR(100) NOT NULL,
  id_usuario INT NOT NULL UNIQUE,
  CONSTRAINT fk_admin_usuario FOREIGN KEY (id_usuario) REFERENCES t_usuario(id_usuario) ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE t_categoria (
  id_categoria INT AUTO_INCREMENT PRIMARY KEY,
  nombre_categoria VARCHAR(100) NOT NULL UNIQUE,
  descripcion_categoria VARCHAR(255) NULL
) ENGINE=InnoDB;

CREATE TABLE t_producto (
  id_producto INT AUTO_INCREMENT PRIMARY KEY,
  nombre_juguete VARCHAR(150) NOT NULL,
  descripcion_pedagogica TEXT NOT NULL,
  precio DECIMAL(10,2) NOT NULL,
  stock_actual INT NOT NULL DEFAULT 0,
  id_categoria INT NOT NULL,
  imagen_url VARCHAR(500) NULL,
  CONSTRAINT chk_producto_precio CHECK (precio >= 0),
  CONSTRAINT chk_producto_stock CHECK (stock_actual >= 0),
  CONSTRAINT fk_producto_categoria FOREIGN KEY (id_categoria) REFERENCES t_categoria(id_categoria) ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE t_carrito (
  id_carrito INT AUTO_INCREMENT PRIMARY KEY,
  id_cliente INT NOT NULL,
  fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  monto_total_temporal DECIMAL(10,2) NOT NULL DEFAULT 0,
  CONSTRAINT fk_carrito_cliente FOREIGN KEY (id_cliente) REFERENCES t_cliente(id_cliente) ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE t_detalle_carrito (
  id_detalle_carrito INT AUTO_INCREMENT PRIMARY KEY,
  id_carrito INT NOT NULL,
  id_producto INT NOT NULL,
  cantidad INT NOT NULL,
  precio_unitario DECIMAL(10,2) NOT NULL,
  subtotal DECIMAL(10,2) NOT NULL,
  CONSTRAINT chk_detalle_carrito_cantidad CHECK (cantidad > 0),
  CONSTRAINT fk_detalle_carrito_carrito FOREIGN KEY (id_carrito) REFERENCES t_carrito(id_carrito) ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_detalle_carrito_producto FOREIGN KEY (id_producto) REFERENCES t_producto(id_producto) ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE t_pedido (
  id_pedido INT AUTO_INCREMENT PRIMARY KEY,
  id_cliente INT NOT NULL,
  fecha_pedido DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  estado_pedido VARCHAR(30) NOT NULL,
  subtotal DECIMAL(10,2) NOT NULL DEFAULT 0,
  igv DECIMAL(10,2) NOT NULL DEFAULT 0,
  total DECIMAL(10,2) NOT NULL DEFAULT 0,
  modalidad_entrega VARCHAR(20) NOT NULL DEFAULT 'RECOJO_TIENDA',
  fecha_listo_recojo DATETIME NULL,
  fecha_entrega DATETIME NULL,
  CONSTRAINT fk_pedido_cliente FOREIGN KEY (id_cliente) REFERENCES t_cliente(id_cliente) ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE t_detalle_pedido (
  id_detalle INT AUTO_INCREMENT PRIMARY KEY,
  id_pedido INT NOT NULL,
  id_producto INT NOT NULL,
  cantidad INT NOT NULL,
  precio_unitario DECIMAL(10,2) NOT NULL,
  subtotal DECIMAL(10,2) NOT NULL,
  CONSTRAINT chk_detalle_pedido_cantidad CHECK (cantidad > 0),
  CONSTRAINT chk_detalle_pedido_precio CHECK (precio_unitario >= 0),
  CONSTRAINT chk_detalle_pedido_subtotal CHECK (subtotal >= 0),
  CONSTRAINT fk_detalle_pedido_pedido FOREIGN KEY (id_pedido) REFERENCES t_pedido(id_pedido) ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_detalle_pedido_producto FOREIGN KEY (id_producto) REFERENCES t_producto(id_producto) ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE t_movimiento_inventario (
  id_movimiento INT AUTO_INCREMENT PRIMARY KEY,
  fecha_movimiento DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  tipo_movimiento VARCHAR(20) NOT NULL,
  motivo VARCHAR(150) NOT NULL,
  id_administrador INT NULL,
  id_pedido INT NULL,
  observacion VARCHAR(255) NULL,
  CONSTRAINT fk_movimiento_admin FOREIGN KEY (id_administrador) REFERENCES t_administrador(id_administrador) ON UPDATE CASCADE ON DELETE SET NULL,
  CONSTRAINT fk_movimiento_pedido FOREIGN KEY (id_pedido) REFERENCES t_pedido(id_pedido) ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE t_detalle_movimiento (
  id_detalle_movimiento INT AUTO_INCREMENT PRIMARY KEY,
  id_movimiento INT NOT NULL,
  id_producto INT NOT NULL,
  cantidad INT NOT NULL,
  stock_anterior INT NOT NULL,
  stock_posterior INT NOT NULL,
  CONSTRAINT chk_detalle_movimiento_cantidad CHECK (cantidad > 0),
  CONSTRAINT chk_detalle_movimiento_stock_anterior CHECK (stock_anterior >= 0),
  CONSTRAINT chk_detalle_movimiento_stock_posterior CHECK (stock_posterior >= 0),
  CONSTRAINT fk_detalle_movimiento_movimiento FOREIGN KEY (id_movimiento) REFERENCES t_movimiento_inventario(id_movimiento) ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_detalle_movimiento_producto FOREIGN KEY (id_producto) REFERENCES t_producto(id_producto) ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE t_contacto (
  id_contacto INT AUTO_INCREMENT PRIMARY KEY,
  nombre_remitente VARCHAR(150) NOT NULL,
  correo_remitente VARCHAR(150) NOT NULL,
  asunto VARCHAR(150) NOT NULL,
  mensaje TEXT NOT NULL,
  fecha_envio DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE t_comprobante (
  id_comprobante INT AUTO_INCREMENT PRIMARY KEY,
  id_pedido INT NOT NULL UNIQUE,
  tipo_comprobante VARCHAR(20) NOT NULL,
  serie VARCHAR(10) NOT NULL,
  numero VARCHAR(20) NOT NULL,
  fecha_emision DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  metodo_pago VARCHAR(30) NOT NULL,
  estado_comprobante VARCHAR(20) NOT NULL DEFAULT 'EMITIDO',
  CONSTRAINT fk_comprobante_pedido FOREIGN KEY (id_pedido) REFERENCES t_pedido(id_pedido) ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE t_pago (
  id_pago INT AUTO_INCREMENT PRIMARY KEY,
  id_pedido INT NOT NULL UNIQUE,
  metodo_pago VARCHAR(20) NOT NULL,
  estado_pago VARCHAR(20) NOT NULL,
  monto DECIMAL(10,2) NOT NULL,
  celular VARCHAR(9) NULL,
  referencia VARCHAR(60) NOT NULL UNIQUE,
  tipo_comprobante VARCHAR(20) NOT NULL,
  fecha_solicitud DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  fecha_confirmacion DATETIME NULL,
  monto_recibido DECIMAL(10,2) NULL,
  vuelto DECIMAL(10,2) NULL,
  id_administrador_confirmacion INT NULL,
  CONSTRAINT chk_pago_metodo CHECK (metodo_pago IN ('YAPE','PLIN','EFECTIVO')),
  CONSTRAINT chk_pago_estado CHECK (estado_pago IN ('PENDIENTE','APROBADO','RECHAZADO','ANULADO')),
  CONSTRAINT chk_pago_monto CHECK (monto > 0),
  CONSTRAINT chk_pago_tipo_comprobante CHECK (tipo_comprobante IN ('BOLETA','FACTURA')),
  CONSTRAINT chk_pago_recibido CHECK (monto_recibido IS NULL OR monto_recibido >= 0),
  CONSTRAINT chk_pago_vuelto CHECK (vuelto IS NULL OR vuelto >= 0),
  CONSTRAINT fk_pago_pedido FOREIGN KEY (id_pedido) REFERENCES t_pedido(id_pedido) ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_pago_admin_confirmacion FOREIGN KEY (id_administrador_confirmacion) REFERENCES t_administrador(id_administrador) ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB;

-- Catálogo inicial solicitado: DNI, RUC10, RUC20 y CE.
INSERT INTO t_tipo_documento (nombre, abreviatura, longitud_min, longitud_max, activo) VALUES
('Documento Nacional de Identidad','DNI',8,8,TRUE),
('RUC 10 - Persona natural','RUC10',11,11,TRUE),
('RUC 20 - Persona jurídica','RUC20',11,11,TRUE),
('Carnet de Extranjería','CE',9,9,TRUE);
