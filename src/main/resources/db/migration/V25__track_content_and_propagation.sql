-- ============================================================
-- V25: "Cambios sin propagar".
--
--   block.content_updated_at  : ultima edicion del CONTENIDO (dias/sets) del bloque.
--   block_assignment.last_propagated_at : ultima propagacion del maestro a esa copia.
--
--   Una asignacion viva tiene cambios pendientes si
--     source_block.content_updated_at > last_propagated_at.
--
--   Backfill: lo existente arranca "sin cambios pendientes" (= created_at).
-- ============================================================

ALTER TABLE block ADD COLUMN content_updated_at timestamp(6) with time zone;
UPDATE block SET content_updated_at = created_at WHERE content_updated_at IS NULL;

ALTER TABLE block_assignment ADD COLUMN last_propagated_at timestamp(6) with time zone;
UPDATE block_assignment SET last_propagated_at = created_at WHERE last_propagated_at IS NULL;
