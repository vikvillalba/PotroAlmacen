-- Al devolverse un préstamo se registra el día real en que regresó el equipo y en qué condición (BUENO o DANADO).
-- Los dos datos nacen juntos: o están ambos (préstamo devuelto) o ninguno (todavía no se devuelve).
-- Los préstamos ya devueltos antes de este cambio quedan sin estos datos: no se puede saber cuándo ni cómo volvieron.
ALTER TABLE pre_prestamo
    ADD COLUMN fecha_devolucion_real DATE NULL AFTER fecha_devolucion_proyectada,
    ADD COLUMN condicion_devolucion VARCHAR(10) NULL AFTER fecha_devolucion_real,
    ADD CONSTRAINT chk_pre_prestamo_devolucion_real
        CHECK (fecha_devolucion_real IS NULL OR fecha_devolucion_real >= fecha_prestamo),
    ADD CONSTRAINT chk_pre_prestamo_devolucion_completa
        CHECK ((fecha_devolucion_real IS NULL) = (condicion_devolucion IS NULL));