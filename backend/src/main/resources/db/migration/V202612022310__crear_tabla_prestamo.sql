-- Préstamos de equipo (módulo Préstamos). El equipo, el empleado y el área son de otros módulos: se enlazan por id
-- con llave foránea en la base de datos (así no se puede prestar un equipo, a un empleado o para un área que no
-- existen), pero sin relación JPA entre módulos. Un registro con historial no se borra en cascada.
-- Un préstamo puede incluir varios equipos: van en pre_prestamo_equipo.
CREATE TABLE pre_prestamo (
                              id BIGINT AUTO_INCREMENT PRIMARY KEY,
                              folio VARCHAR(20) NOT NULL UNIQUE,
                              empleado_id BIGINT NOT NULL,
                              autorizo_id BIGINT NOT NULL,
                              area_id BIGINT NOT NULL,
                              estado VARCHAR(20) NOT NULL,
                              fecha_prestamo DATE NOT NULL,
                              fecha_devolucion_proyectada DATE NOT NULL,
                              observaciones VARCHAR(500) NULL,
                              firma_solicitante BOOLEAN NOT NULL DEFAULT FALSE,
                              version BIGINT NOT NULL DEFAULT 0,
                              CONSTRAINT fk_pre_prestamo_empleado FOREIGN KEY (empleado_id) REFERENCES per_empleado (id),
                              CONSTRAINT fk_pre_prestamo_autorizo FOREIGN KEY (autorizo_id) REFERENCES per_empleado (id),
                              CONSTRAINT fk_pre_prestamo_area FOREIGN KEY (area_id) REFERENCES are_area (id),
                              CONSTRAINT chk_pre_prestamo_fechas CHECK (fecha_devolucion_proyectada >= fecha_prestamo),
                              INDEX idx_pre_prestamo_empleado_estado (empleado_id, estado),
                              INDEX idx_pre_prestamo_devolucion_proyectada (fecha_devolucion_proyectada)
);

CREATE TABLE pre_prestamo_equipo (
                                     id BIGINT AUTO_INCREMENT PRIMARY KEY,
                                     prestamo_id BIGINT NOT NULL,
                                     equipo_id BIGINT NOT NULL,
                                     CONSTRAINT fk_pre_prestamo_equipo_prestamo FOREIGN KEY (prestamo_id) REFERENCES pre_prestamo (id) ON DELETE CASCADE,
                                     CONSTRAINT fk_pre_prestamo_equipo_equipo FOREIGN KEY (equipo_id) REFERENCES mat_equipo (id),
                                     CONSTRAINT uq_pre_prestamo_equipo UNIQUE (prestamo_id, equipo_id)
);