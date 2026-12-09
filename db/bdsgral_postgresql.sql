-- Base de datos SGRAL (PostgreSQL)

-- CREATE DATABASE bdsgral WITH ENCODING = 'UTF8';

-- Usuarios administrativos y operativos
CREATE TABLE usuario (
    id_usuario SERIAL PRIMARY KEY,
    username VARCHAR(40) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    nombres VARCHAR(80) NOT NULL,
    apellidos VARCHAR(80) NOT NULL,
    rol VARCHAR(20) NOT NULL CHECK (rol IN ('ADMIN', 'BIBLIOTECARIO')),
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Lectores de la biblioteca
CREATE TABLE lector (
    id_lector SERIAL PRIMARY KEY,
    codigo_lector VARCHAR(15) NOT NULL UNIQUE,
    dni CHAR(8) NOT NULL UNIQUE,
    nombres VARCHAR(80) NOT NULL,
    apellidos VARCHAR(80) NOT NULL,
    correo VARCHAR(100) UNIQUE,
    telefono VARCHAR(15),
    direccion VARCHAR(150),
    password_acceso VARCHAR(255) NOT NULL,
    estado VARCHAR(15) NOT NULL DEFAULT 'HABILITADO'
        CHECK (estado IN ('HABILITADO', 'MOROSO', 'SUSPENDIDO')),
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    fecha_registro DATE NOT NULL DEFAULT CURRENT_DATE
);

-- Categorías bibliográficas
CREATE TABLE categoria (
    id_categoria SERIAL PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL UNIQUE,
    descripcion VARCHAR(200),
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

-- Editoriales
CREATE TABLE editorial (
    id_editorial SERIAL PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL UNIQUE,
    pais VARCHAR(60),
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

-- Autores
CREATE TABLE autor (
    id_autor SERIAL PRIMARY KEY,
    nombres VARCHAR(80) NOT NULL,
    apellidos VARCHAR(80) NOT NULL,
    nacionalidad VARCHAR(60),
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

-- Libros
CREATE TABLE libro (
    id_libro SERIAL PRIMARY KEY,
    isbn VARCHAR(20) NOT NULL UNIQUE,
    titulo VARCHAR(200) NOT NULL,
    anio_publicacion INTEGER CHECK (anio_publicacion >= 1500),
    edicion VARCHAR(30),
    id_categoria INTEGER NOT NULL REFERENCES categoria(id_categoria) ON UPDATE CASCADE ON DELETE RESTRICT,
    id_editorial INTEGER NOT NULL REFERENCES editorial(id_editorial) ON UPDATE CASCADE ON DELETE RESTRICT,
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

-- Relación libro - autor
CREATE TABLE libro_autor (
    id_libro INTEGER NOT NULL REFERENCES libro(id_libro) ON UPDATE CASCADE ON DELETE CASCADE,
    id_autor INTEGER NOT NULL REFERENCES autor(id_autor) ON UPDATE CASCADE ON DELETE RESTRICT,
    rol_autoria VARCHAR(30) NOT NULL DEFAULT 'Principal',
    PRIMARY KEY (id_libro, id_autor)
);

-- Ejemplares físicos
CREATE TABLE ejemplar (
    id_ejemplar SERIAL PRIMARY KEY,
    codigo_inventario VARCHAR(30) NOT NULL UNIQUE,
    id_libro INTEGER NOT NULL REFERENCES libro(id_libro) ON UPDATE CASCADE ON DELETE RESTRICT,
    ubicacion_estante VARCHAR(40) NOT NULL,
    estado_conservacion VARCHAR(20) NOT NULL DEFAULT 'BUENO'
        CHECK (estado_conservacion IN ('NUEVO', 'BUENO', 'REGULAR', 'DETERIORADO')),
    estado_circulacion VARCHAR(15) NOT NULL DEFAULT 'DISPONIBLE'
        CHECK (estado_circulacion IN ('DISPONIBLE', 'RESERVADO', 'PRESTADO', 'BAJA'))
);

-- Reservas de ejemplares
CREATE TABLE reserva (
    id_reserva SERIAL PRIMARY KEY,
    id_lector INTEGER NOT NULL REFERENCES lector(id_lector) ON UPDATE CASCADE ON DELETE RESTRICT,
    id_ejemplar INTEGER NOT NULL REFERENCES ejemplar(id_ejemplar) ON UPDATE CASCADE ON DELETE RESTRICT,
    fecha_reserva TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_vencimiento TIMESTAMP NOT NULL,
    estado VARCHAR(15) NOT NULL DEFAULT 'ACTIVA'
        CHECK (estado IN ('ACTIVA', 'ATENDIDA', 'CANCELADA', 'VENCIDA')),
    CONSTRAINT chk_reserva_fechas CHECK (fecha_vencimiento > fecha_reserva)
);

-- Préstamos físicos
CREATE TABLE prestamo (
    id_prestamo SERIAL PRIMARY KEY,
    id_lector INTEGER NOT NULL REFERENCES lector(id_lector) ON UPDATE CASCADE ON DELETE RESTRICT,
    id_ejemplar INTEGER NOT NULL REFERENCES ejemplar(id_ejemplar) ON UPDATE CASCADE ON DELETE RESTRICT,
    id_reserva INTEGER UNIQUE REFERENCES reserva(id_reserva) ON UPDATE CASCADE ON DELETE SET NULL,
    id_usuario_salida INTEGER NOT NULL REFERENCES usuario(id_usuario) ON UPDATE CASCADE ON DELETE RESTRICT,
    id_usuario_retorno INTEGER REFERENCES usuario(id_usuario) ON UPDATE CASCADE ON DELETE RESTRICT,
    fecha_prestamo TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_limite DATE NOT NULL,
    fecha_devolucion TIMESTAMP,
    estado VARCHAR(15) NOT NULL DEFAULT 'ACTIVO'
        CHECK (estado IN ('ACTIVO', 'DEVUELTO', 'VENCIDO')),
    observaciones TEXT,
    CONSTRAINT chk_prestamo_retorno CHECK (fecha_devolucion IS NULL OR fecha_devolucion >= fecha_prestamo)
);

-- Multas por devolución tardía
CREATE TABLE multa (
    id_multa SERIAL PRIMARY KEY,
    id_prestamo INTEGER NOT NULL UNIQUE REFERENCES prestamo(id_prestamo) ON UPDATE CASCADE ON DELETE RESTRICT,
    id_lector INTEGER NOT NULL REFERENCES lector(id_lector) ON UPDATE CASCADE ON DELETE RESTRICT,
    dias_retraso INTEGER NOT NULL CHECK (dias_retraso > 0),
    tarifa_aplicada NUMERIC(10,2) NOT NULL CHECK (tarifa_aplicada >= 0),
    monto_total NUMERIC(10,2) NOT NULL CHECK (monto_total > 0),
    estado VARCHAR(15) NOT NULL DEFAULT 'PENDIENTE'
        CHECK (estado IN ('PENDIENTE', 'PAGADA', 'EXONERADA')),
    fecha_generacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_resolucion TIMESTAMP,
    id_usuario_resolucion INTEGER REFERENCES usuario(id_usuario) ON UPDATE CASCADE ON DELETE RESTRICT,
    motivo_exoneracion TEXT,
    CONSTRAINT chk_multa_exoneracion CHECK (
        estado <> 'EXONERADA'
        OR (motivo_exoneracion IS NOT NULL AND char_length(trim(motivo_exoneracion)) >= 15)
    )
);

-- Parámetros del sistema
CREATE TABLE parametro_sistema (
    id_parametro SERIAL PRIMARY KEY,
    clave VARCHAR(50) NOT NULL UNIQUE,
    valor VARCHAR(100) NOT NULL,
    tipo_dato VARCHAR(20) NOT NULL,
    descripcion VARCHAR(200) NOT NULL,
    fecha_actualizacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Indices en llaves foráneas
CREATE INDEX idx_libro_categoria ON libro (id_categoria);
CREATE INDEX idx_libro_editorial ON libro (id_editorial);
CREATE INDEX idx_libro_autor_autor ON libro_autor (id_autor);
CREATE INDEX idx_ejemplar_libro ON ejemplar (id_libro);
CREATE INDEX idx_reserva_lector ON reserva (id_lector);
CREATE INDEX idx_prestamo_lector ON prestamo (id_lector);
CREATE INDEX idx_prestamo_ejemplar ON prestamo (id_ejemplar);
CREATE INDEX idx_prestamo_usuario_salida ON prestamo (id_usuario_salida);
CREATE INDEX idx_multa_usuario_resolucion ON multa (id_usuario_resolucion);

-- Indices de búsqueda frecuente
CREATE INDEX idx_libro_titulo ON libro (titulo);
CREATE INDEX idx_autor_apellidos ON autor (apellidos);
CREATE INDEX idx_lector_apellidos ON lector (apellidos);
CREATE INDEX idx_ejemplar_estado ON ejemplar (estado_circulacion);
CREATE INDEX idx_prestamo_estado_limite ON prestamo (estado, fecha_limite);
CREATE INDEX idx_multa_lector_estado ON multa (id_lector, estado);

-- Evita doble reserva o préstamo activo sobre el mismo ejemplar
CREATE UNIQUE INDEX uq_reserva_ejemplar_activa
    ON reserva (id_ejemplar)
    WHERE estado = 'ACTIVA';

CREATE UNIQUE INDEX uq_prestamo_ejemplar_activo
    ON prestamo (id_ejemplar)
    WHERE estado IN ('ACTIVO', 'VENCIDO');

-- Datos iniciales del sistema
INSERT INTO parametro_sistema (clave, valor, tipo_dato, descripcion) VALUES
('DIAS_MAX_PRESTAMO', '14', 'INTEGER', 'Plazo máximo en días calendario para la devolución de un préstamo'),
('HORAS_VIGENCIA_RESERVA', '48', 'INTEGER', 'Horas de vigencia de una reserva antes de su expiración automática'),
('TARIFA_DIARIA_MORA', '1.50', 'NUMERIC', 'Monto de multa por cada día de retraso en la devolución (S/)'),
('MAX_OPERACIONES_ACTIVAS', '3', 'INTEGER', 'Número máximo de reservas y préstamos activos simultáneos por lector');

INSERT INTO categoria (nombre, descripcion) VALUES
('Ingeniería y Tecnología', 'Sistemas, computación, ingeniería civil y metodología de proyectos'),
('Ciencias Básicas y Matemáticas', 'Cálculo, álgebra, física y química universitaria'),
('Derecho y Ciencias Políticas', 'Derecho constitucional, civil, penal y teoría jurídica'),
('Ciencias Económicas y Administración', 'Economía general, contabilidad, finanzas y gestión'),
('Ciencias de la Salud', 'Anatomía, fisiología, medicina humana y enfermería'),
('Literatura y Humanidades', 'Literatura universal y latinoamericana, historia y filosofía');

INSERT INTO editorial (nombre, pais) VALUES
('McGraw-Hill', 'Estados Unidos'),
('Pearson Educación', 'Reino Unido'),
('Cengage Learning', 'Estados Unidos'),
('Editorial Médica Panamericana', 'España'),
('Alfaguara', 'España'),
('Fondo Editorial PUCP', 'Perú');

INSERT INTO autor (nombres, apellidos, nacionalidad) VALUES
('James', 'Stewart', 'Canadiense'),
('Ian', 'Sommerville', 'Británica'),
('N. Gregory', 'Mankiw', 'Estadounidense'),
('Gerard J.', 'Tortora', 'Estadounidense'),
('Marcial', 'Rubio Correa', 'Peruana'),
('Mario', 'Vargas Llosa', 'Peruana'),
('Raymond A.', 'Serway', 'Estadounidense'),
('Roberto', 'Hernández Sampieri', 'Mexicana');

-- Usuarios de prueba (claves: admin123, biblio123, lector123)
INSERT INTO usuario (username, password_hash, nombres, apellidos, rol, activo) VALUES
('admin', '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9', 'José', 'Picón Canario', 'ADMIN', TRUE),
('biblio', 'f967a64bffbe3f3a3e4fc807778dda8e965dc26a9b2db20ab705f6bc5543b9d7', 'Oswaldo', 'Heredia Nazario', 'BIBLIOTECARIO', TRUE)
ON CONFLICT (username) DO NOTHING;

INSERT INTO lector (codigo_lector, dni, nombres, apellidos, correo, telefono, direccion, password_acceso, estado, activo) VALUES
('LEC-001', '71234567', 'Earvin', 'Perales Mondragón', 'eperales@unprg.edu.pe', '999888777', 'Lambayeque', '3d75d79643ce69834f9ca9d28a82a7bc40934257b62a97f6ce2c9bd6af1bc932', 'HABILITADO', TRUE)
ON CONFLICT (codigo_lector) DO NOTHING;
