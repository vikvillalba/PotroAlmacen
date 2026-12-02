-- Datos mock de equipos (herramienta menor) repartidos en los campus. Requiere mat_equipo (V202612012330).
-- Los números de activo son únicos. La mayoría está DISPONIBLE; unos pocos están PRESTADO o EN_MANTENIMIENTO
-- para probar los filtros de disponibilidad (no hay préstamos reales detrás de los PRESTADO).
INSERT INTO mat_equipo (numero_activo, nombre, categoria, campus, estado) VALUES
                                                                              -- Obregón Náinari
                                                                              ('ACT-0145', 'Martillo de uña',            'HERRAMIENTA_MENOR', 'OBREGON_NAINARI', 'DISPONIBLE'),
                                                                              ('ACT-0310', 'Rodillo para pintar',        'HERRAMIENTA_MENOR', 'OBREGON_NAINARI', 'DISPONIBLE'),
                                                                              ('ACT-0421', 'Aspiradora industrial',      'HERRAMIENTA_MENOR', 'OBREGON_NAINARI', 'DISPONIBLE'),
                                                                              ('ACT-0422', 'Taladro percutor',           'HERRAMIENTA_MENOR', 'OBREGON_NAINARI', 'PRESTADO'),
                                                                              ('ACT-0150', 'Juego de desarmadores',      'HERRAMIENTA_MENOR', 'OBREGON_NAINARI', 'DISPONIBLE'),
                                                                              -- Obregón Centro
                                                                              ('ACT-0201', 'Escalera de tijera 6 pies',  'HERRAMIENTA_MENOR', 'OBREGON_CENTRO',  'DISPONIBLE'),
                                                                              ('ACT-0202', 'Pistola de calor',           'HERRAMIENTA_MENOR', 'OBREGON_CENTRO',  'DISPONIBLE'),
                                                                              ('ACT-0203', 'Llave stillson 14"',         'HERRAMIENTA_MENOR', 'OBREGON_CENTRO',  'DISPONIBLE'),
                                                                              ('ACT-0204', 'Carretilla de carga',        'HERRAMIENTA_MENOR', 'OBREGON_CENTRO',  'DISPONIBLE'),
                                                                              -- Navojoa Sur
                                                                              ('ACT-0301', 'Pulidora angular 4 1/2"',    'HERRAMIENTA_MENOR', 'NAVOJOA_SUR',     'DISPONIBLE'),
                                                                              ('ACT-0302', 'Multímetro digital',         'HERRAMIENTA_MENOR', 'NAVOJOA_SUR',     'DISPONIBLE'),
                                                                              ('ACT-0303', 'Cortadora de azulejo',       'HERRAMIENTA_MENOR', 'NAVOJOA_SUR',     'PRESTADO'),
                                                                              ('ACT-0304', 'Pinza de presión',           'HERRAMIENTA_MENOR', 'NAVOJOA_SUR',     'DISPONIBLE'),
                                                                              -- Guaymas
                                                                              ('ACT-0501', 'Sierra circular 7 1/4"',     'HERRAMIENTA_MENOR', 'GUAYMAS',         'DISPONIBLE'),
                                                                              ('ACT-0502', 'Hidrolavadora',              'HERRAMIENTA_MENOR', 'GUAYMAS',         'DISPONIBLE'),
                                                                              ('ACT-0503', 'Nivel de burbuja 24"',       'HERRAMIENTA_MENOR', 'GUAYMAS',         'DISPONIBLE'),
                                                                              ('ACT-0504', 'Cautín tipo lápiz',          'HERRAMIENTA_MENOR', 'GUAYMAS',         'DISPONIBLE'),
                                                                              -- Empalme
                                                                              ('ACT-0601', 'Martillo de goma',           'HERRAMIENTA_MENOR', 'EMPALME',         'DISPONIBLE'),
                                                                              ('ACT-0602', 'Compresor portátil',         'HERRAMIENTA_MENOR', 'EMPALME',         'DISPONIBLE'),
                                                                              ('ACT-0603', 'Flexómetro 8 m',             'HERRAMIENTA_MENOR', 'EMPALME',         'DISPONIBLE');