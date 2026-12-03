-- Datos semilla de los materiales catalogados en cada área, con la cantidad máxima que se le puede entregar al área
-- en una solicitud. Las áreas son las de datos_mock_areas y los materiales los de datos_semilla_materiales.
INSERT INTO are_area_material (area_id, codigo_material, cantidad)
SELECT a.id, x.codigo_material, x.cantidad
FROM (
    SELECT 'Edificio Académico A' AS nombre_area, 'SG-0001' AS codigo_material, 4 AS cantidad
    UNION ALL SELECT 'Edificio Académico A', 'SG-0002', 4
    UNION ALL SELECT 'Edificio Académico A', 'SG-0003', 6
    UNION ALL SELECT 'Edificio Académico A', 'SG-0004', 12
    UNION ALL SELECT 'Edificio Académico A', 'SG-0005', 6
    UNION ALL SELECT 'Edificio Académico A', 'SG-0007', 2
    UNION ALL SELECT 'Edificio Académico A', 'SG-0008', 2
    UNION ALL SELECT 'Laboratorio de Cómputo', 'SG-0001', 2
    UNION ALL SELECT 'Laboratorio de Cómputo', 'SG-0005', 4
    UNION ALL SELECT 'Laboratorio de Cómputo', 'SG-0006', 4
    UNION ALL SELECT 'Oficinas Administrativas', 'SG-0001', 3
    UNION ALL SELECT 'Oficinas Administrativas', 'SG-0003', 4
    UNION ALL SELECT 'Oficinas Administrativas', 'SG-0004', 8
    UNION ALL SELECT 'Oficinas Administrativas', 'SG-0005', 4
    UNION ALL SELECT 'Oficinas Administrativas', 'SG-0006', 6
    UNION ALL SELECT 'Almacén General', 'SG-0005', 4
    UNION ALL SELECT 'Almacén General', 'SG-0007', 2
    UNION ALL SELECT 'Almacén General', 'PIN-0001', 2
    UNION ALL SELECT 'Almacén General', 'FER-0001', 5
    UNION ALL SELECT 'Gimnasio Universitario', 'SG-0002', 6
    UNION ALL SELECT 'Gimnasio Universitario', 'SG-0003', 6
    UNION ALL SELECT 'Gimnasio Universitario', 'SG-0004', 12
    UNION ALL SELECT 'Gimnasio Universitario', 'SG-0008', 2
    UNION ALL SELECT 'Gimnasio Universitario', 'ELE-0001', 4
) x
JOIN are_area a ON a.nombre_area = x.nombre_area
JOIN mat_material m ON m.codigo = x.codigo_material
ON DUPLICATE KEY UPDATE cantidad = are_area_material.cantidad;
