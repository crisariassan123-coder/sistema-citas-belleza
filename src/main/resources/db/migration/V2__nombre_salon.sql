-- =============================================================================
-- V2: Se cambia el nombre del salón de "Salón Aurora" a "Salón de Belleza".
-- Solo se actualiza si la dueña no lo ha cambiado ya desde el panel.
-- =============================================================================
UPDATE configuracion
SET nombre_salon = 'Salón de Belleza'
WHERE id = 1 AND nombre_salon = 'Salón Aurora';
