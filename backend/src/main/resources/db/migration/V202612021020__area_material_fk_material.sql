-- are_area_material ya no guarda el nombre del material: se consulta al módulo Materiales por su código.
-- El código pasa a ser llave foránea hacia mat_material.codigo (único), así un área no puede tener asignado un
-- material que no existe. Antes de crear la FK se quitan las asignaciones a materiales inexistentes.
DELETE am
FROM are_area_material am
LEFT JOIN mat_material m ON m.codigo = am.codigo_material
WHERE m.id IS NULL;

ALTER TABLE are_area_material
    DROP COLUMN nombre_material,
    ADD CONSTRAINT fk_are_area_material_material FOREIGN KEY (codigo_material) REFERENCES mat_material (codigo)
        ON UPDATE CASCADE ON DELETE CASCADE;
