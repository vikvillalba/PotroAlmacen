-- Equipos de Mantenimiento (herramientas y similares) que se prestan. Módulo Materiales.
-- El préstamo es de otro módulo: aquí no hay FK hacia él.
CREATE TABLE mat_equipo (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    numero_activo VARCHAR(30) NOT NULL UNIQUE,
    nombre VARCHAR(500) NOT NULL,
    categoria VARCHAR(120) NOT NULL,
    campus VARCHAR(80) NOT NULL,
    estado VARCHAR(30) NOT NULL DEFAULT 'DISPONIBLE',
    version BIGINT NOT NULL DEFAULT 0,
    INDEX idx_mat_equipo_campus_estado (campus, estado)
);