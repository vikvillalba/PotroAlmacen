-- El dominio del préstamo trae, por cada equipo, su número de activo y su nombre. Se guardan junto con el equipo del
-- préstamo (como la boleta guarda el nombre del material): así el historial conserva cómo se llamaba el equipo al
-- prestarse y el adaptador de Salidas no necesita consultar a Materiales para leer un préstamo.
ALTER TABLE pre_prestamo_equipo
    ADD COLUMN numero_activo VARCHAR(30) NOT NULL DEFAULT '' AFTER equipo_id,
    ADD COLUMN nombre_equipo VARCHAR(500) NOT NULL DEFAULT '' AFTER numero_activo;

-- Si ya había equipos prestados, se completan con los datos actuales del equipo.
UPDATE pre_prestamo_equipo pe
    JOIN mat_equipo e ON e.id = pe.equipo_id
    SET pe.numero_activo = e.numero_activo,
        pe.nombre_equipo = e.nombre;

ALTER TABLE pre_prestamo_equipo
    ALTER COLUMN numero_activo DROP DEFAULT,
ALTER COLUMN nombre_equipo DROP DEFAULT;