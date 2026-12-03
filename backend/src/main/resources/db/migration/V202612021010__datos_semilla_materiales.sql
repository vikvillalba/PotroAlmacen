-- Datos semilla de materiales (módulo Materiales) en el campus Obregón Náinari.
-- Si alguna base ya tiene un material con el mismo código, se conserva el existente.
INSERT INTO mat_material
    (codigo, campus, nombre, categoria, unidad_medida, presentacion, contenido_presentacion, precio_unitario,
     cantidad, stock_minimo, stock_maximo, uso_precauciones, limite_entrega_empleado, periodo_limite_dias)
VALUES
    ('SG-0001', 'OBREGON_NAINARI', 'Limpiador multiusos', 'SERVICIOS_GENERALES', 'LITRO', 'GALON', 'Galón de 4 L',
     85.00, 40, 10, 100, 'Diluir 1:10 en agua. No mezclar con cloro.', 4, 7),
    ('SG-0002', 'OBREGON_NAINARI', 'Cloro', 'SERVICIOS_GENERALES', 'LITRO', 'GALON', 'Galón de 3.78 L',
     45.50, 50, 10, 120, 'Usar guantes. No mezclar con amoniaco ni limpiadores ácidos.', 4, 7),
    ('SG-0003', 'OBREGON_NAINARI', 'Jabón líquido para manos', 'SERVICIOS_GENERALES', 'LITRO', 'BOTELLA',
     'Botella de 1 L', 38.00, 60, 15, 150, NULL, 6, 7),
    ('SG-0004', 'OBREGON_NAINARI', 'Papel higiénico jumbo', 'SERVICIOS_GENERALES', 'PIEZA', 'ROLLO',
     'Rollo de 500 m', 52.00, 120, 30, 300, NULL, 12, 7),
    ('SG-0005', 'OBREGON_NAINARI', 'Bolsa para basura negra', 'SERVICIOS_GENERALES', 'PIEZA', 'PAQUETE',
     '10 bolsas de 90 x 120 cm', 35.00, 80, 20, 200, NULL, 6, 7),
    ('SG-0006', 'OBREGON_NAINARI', 'Toalla interdoblada para manos', 'SERVICIOS_GENERALES', 'PIEZA', 'PAQUETE',
     'Paquete de 100 hojas', 29.90, 90, 20, 200, NULL, 8, 7),
    ('SG-0007', 'OBREGON_NAINARI', 'Escoba de abanico', 'SERVICIOS_GENERALES', 'PIEZA', 'PIEZA_INDIVIDUAL', NULL,
     65.00, 25, 5, 50, NULL, 1, 30),
    ('SG-0008', 'OBREGON_NAINARI', 'Trapeador de algodón', 'SERVICIOS_GENERALES', 'PIEZA', 'PIEZA_INDIVIDUAL', NULL,
     70.00, 20, 5, 50, 'Enjuagar y secar después de cada uso.', 1, 30),
    ('PIN-0001', 'OBREGON_NAINARI', 'Pintura vinílica blanca', 'PINTURA', 'LITRO', 'CUBETA', 'Cubeta de 19 L',
     1250.00, 15, 3, 30, 'Aplicar en lugares ventilados.', 2, 30),
    ('ELE-0001', 'OBREGON_NAINARI', 'Lámpara LED de 18 W', 'MATERIAL_ELECTRICO', 'PIEZA', 'CAJA', 'Caja con 1 pieza',
     95.00, 40, 10, 80, 'Desconectar la corriente antes de instalar.', 4, 30),
    ('FER-0001', 'OBREGON_NAINARI', 'Cinta de aislar', 'FERRETERIA', 'PIEZA', 'ROLLO', 'Rollo de 18 m',
     18.50, 60, 10, 120, NULL, 5, 30)
ON DUPLICATE KEY UPDATE codigo = codigo;
