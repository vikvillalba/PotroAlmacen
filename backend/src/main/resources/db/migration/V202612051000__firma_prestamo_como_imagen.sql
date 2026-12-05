-- La firma del solicitante deja de ser una marca (BOOLEAN) y pasa a ser la imagen que manda el front.
-- Un BOOLEAN no se puede convertir en imagen: se reemplaza la columna y los préstamos existentes quedan sin firma.
ALTER TABLE pre_prestamo DROP COLUMN firma_solicitante;
ALTER TABLE pre_prestamo ADD COLUMN firma_solicitante LONGBLOB NULL AFTER observaciones;
