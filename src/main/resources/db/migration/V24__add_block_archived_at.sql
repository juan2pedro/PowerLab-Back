-- ============================================================
-- V24: Archivado de bloques (biblioteca: seccion "Terminados").
--
--   archived_at NULL = bloque activo; con fecha = archivado. El estado de una
--   copia asignada lo marca su asignacion, no esta columna (el back rechaza
--   archivar/editar una copia asignada con 403).
-- ============================================================

ALTER TABLE block ADD COLUMN archived_at timestamp(6) with time zone;
