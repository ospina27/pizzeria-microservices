-- Esquema relacional de Pizzería La Bella Napoli
-- pizzeria_db

-- Tabla A: usuarios (clientes y administradores).
CREATE TABLE IF NOT EXISTS usuarios (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    telefono VARCHAR(25) NOT NULL,
    direccion VARCHAR(200) NOT NULL,
    password VARCHAR(255) NOT NULL,
    rol VARCHAR(30) NOT NULL DEFAULT 'CLIENTE',
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    fecha_registro TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Tabla B: catálogo de pizzas.
CREATE TABLE IF NOT EXISTS pizzas (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL UNIQUE,
    descripcion VARCHAR(300) NOT NULL,
    tamano VARCHAR(30) NOT NULL,
    precio NUMERIC(10, 2) NOT NULL CHECK (precio > 0),
    disponible BOOLEAN NOT NULL DEFAULT TRUE,
    imagen_url VARCHAR(300)
);

-- Tabla D: ingredientes asociados a cada pizza (FK a pizzas).
CREATE TABLE IF NOT EXISTS ingredientes (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL,
    es_extra BOOLEAN NOT NULL DEFAULT FALSE,
    costo_adicional NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    disponible BOOLEAN NOT NULL DEFAULT TRUE,
    pizza_id BIGINT NOT NULL,
    CONSTRAINT fk_ingrediente_pizza
        FOREIGN KEY (pizza_id) REFERENCES pizzas(id)
        ON DELETE CASCADE
);

-- Tabla C: pedidos de clientes (FK a usuarios y pizzas).
CREATE TABLE IF NOT EXISTS pedidos (
    id BIGSERIAL PRIMARY KEY,
    usuario_id BIGINT NOT NULL,
    pizza_id BIGINT NOT NULL,
    cantidad INTEGER NOT NULL CHECK (cantidad > 0),
    total NUMERIC(10, 2) NOT NULL CHECK (total >= 0),
    estado VARCHAR(30) NOT NULL DEFAULT 'PENDIENTE',
    direccion_entrega VARCHAR(200) NOT NULL,
    notas VARCHAR(250),
    fecha_pedido TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pedido_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
        ON DELETE RESTRICT,
    CONSTRAINT fk_pedido_pizza
        FOREIGN KEY (pizza_id) REFERENCES pizzas(id)
        ON DELETE RESTRICT
);

-- Datos iniciales de usuarios.z
INSERT INTO usuarios (nombre, email, telefono, direccion, password, rol, activo) VALUES
('Administrador Napoli', 'admin@bellanapoli.com', '3105550100', 'Calle 27 # 25-10, Tuluá', 'admin123', 'ADMIN', TRUE),
('Laura Martínez', 'laura.martinez@correo.com', '3154440101', 'Carrera 30 # 18-45, Tuluá', 'cliente123', 'CLIENTE', TRUE),
('Carlos Gómez', 'carlos.gomez@correo.com', '3203330102', 'Avenida Cali # 12-20, Tuluá', 'cliente123', 'CLIENTE', TRUE),
('Sofía Rodríguez', 'sofia.rodriguez@correo.com', '3112220103', 'Barrio Victoria Calle 32 # 20-15, Tuluá', 'cliente123', 'CLIENTE', TRUE)
ON CONFLICT (email) DO NOTHING;

-- Datos iniciales de pizzas.
INSERT INTO pizzas (nombre, descripcion, tamano, precio, disponible, imagen_url) VALUES
('Margarita Clásica', 'Salsa de tomate artesanal, queso mozzarella fresco, albahaca y aceite de oliva.', 'MEDIANA', 28000.00, TRUE, 'https://images.unsplash.com/photo-1574071318508-1cdbab80d002?w=600'),
('Pepperoni Suprema', 'Doble porción de pepperoni curado sobre base de mozzarella gratinado y orégano.', 'GRANDE', 38000.00, TRUE, 'https://images.unsplash.com/photo-1628840042765-356cda07504e?w=600'),
('Hawaiana Tropical', 'Jamón ahumado seleccionado, piña caramelizada y queso mozzarella fundido.', 'MEDIANA', 32000.00, TRUE, 'https://images.unsplash.com/photo-1565299624946-b28f40a0ae38?w=600'),
('Cuatro Quesos', 'Mezcla cremosa de mozzarella, parmesano, gorgonzola y queso provolone.', 'GRANDE', 42000.00, TRUE, 'https://images.unsplash.com/photo-1513104890138-7c749659a591?w=600'),
('Pollo con Champiñones', 'Pechuga desmechada a la crema, champiñones frescos salteados y finas hierbas.', 'FAMILIAR', 48000.00, TRUE, 'https://images.unsplash.com/photo-1593560708920-61dd98c46a4e?w=600')
ON CONFLICT (nombre) DO NOTHING;

-- Inserts idempotentes vinculados al nombre de pizza, sin asumir IDs.
INSERT INTO ingredientes (nombre, es_extra, costo_adicional, disponible, pizza_id)
SELECT seed.nombre, seed.es_extra, seed.costo, TRUE, p.id
FROM (VALUES
 ('Mozzarella Fresca', FALSE, 0.00, 'Margarita Clásica'),
 ('Albahaca Orgánica', FALSE, 0.00, 'Margarita Clásica'),
 ('Borde de Queso', TRUE, 6000.00, 'Margarita Clásica'),
 ('Pepperoni Curado', FALSE, 0.00, 'Pepperoni Suprema'),
 ('Jalapeños Encurtidos', TRUE, 4000.00, 'Pepperoni Suprema'),
 ('Piña Caramelizada', FALSE, 0.00, 'Hawaiana Tropical'),
 ('Jamón Ahumado', FALSE, 0.00, 'Hawaiana Tropical'),
 ('Queso Gorgonzola', FALSE, 0.00, 'Cuatro Quesos'),
 ('Champiñones Frescos', FALSE, 0.00, 'Pollo con Champiñones'),
 ('Extra Pollo Desmechado', TRUE, 7000.00, 'Pollo con Champiñones')
) AS seed(nombre, es_extra, costo, pizza_nombre)
JOIN pizzas p ON p.nombre = seed.pizza_nombre
WHERE NOT EXISTS (SELECT 1 FROM ingredientes i WHERE i.nombre = seed.nombre AND i.pizza_id = p.id);

-- Datos iniciales de pedidos.
INSERT INTO pedidos (usuario_id, pizza_id, cantidad, total, estado, direccion_entrega, notas)
SELECT u.id, p.id, seed.cantidad, seed.total, seed.estado, u.direccion, seed.notas
FROM (VALUES
 ('laura.martinez@correo.com','Margarita Clásica',2,56000.00,'ENTREGADO','Sin cebolla, bien horneada'),
 ('carlos.gomez@correo.com','Pepperoni Suprema',1,38000.00,'EN_HORNO','Agregar sobres de picante'),
 ('sofia.rodriguez@correo.com','Cuatro Quesos',1,42000.00,'EN_CAMINO','Llamar al llegar'),
 ('laura.martinez@correo.com','Pollo con Champiñones',1,48000.00,'PENDIENTE','Para compartir en familia')
) AS seed(email,pizza_nombre,cantidad,total,estado,notas)
JOIN usuarios u ON u.email=seed.email JOIN pizzas p ON p.nombre=seed.pizza_nombre
WHERE NOT EXISTS (SELECT 1 FROM pedidos o WHERE o.usuario_id=u.id AND o.pizza_id=p.id AND o.notas=seed.notas);
