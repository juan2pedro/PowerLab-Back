-- ============================================================
-- V23: Enlace de video de tecnica del ejercicio (solo URL, no se
--   alojan ficheros). exercise.demo_video_url = el que trae la
--   columna VIDEO del Excel del coach. Opcional. La validacion de
--   dominios permitidos (youtube, drive, instagram, tiktok) vive en
--   la capa DTO (@VideoUrl).
--   (El video de ejecucion del atleta -workout_entry.video_url- se
--    hara mas adelante, cuando se implemente tambien en la UI.)
-- ============================================================

alter table exercise add column demo_video_url varchar(500);
