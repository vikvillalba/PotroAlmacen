-- El límite de entrega por empleado y su periodo pasan a ser obligatorios en todo material.
-- Los materiales que ya existían sin límite reciben uno amplio para no bloquear entregas: su stock máximo (o su
-- existencia actual si no tiene máximo) cada 30 días. Conviene revisarlos y ajustarlos desde la aplicación.
UPDATE mat_material
SET limite_entrega_empleado = GREATEST(COALESCE(stock_maximo, cantidad), 1),
    periodo_limite_dias = 30
WHERE limite_entrega_empleado IS NULL OR periodo_limite_dias IS NULL;

ALTER TABLE mat_material
    DROP CHECK chk_mat_material_limite_entrega;

ALTER TABLE mat_material
    MODIFY COLUMN limite_entrega_empleado INT NOT NULL,
    MODIFY COLUMN periodo_limite_dias INT NOT NULL,
    ADD CONSTRAINT chk_mat_material_limite_entrega CHECK (limite_entrega_empleado > 0 AND periodo_limite_dias > 0);
