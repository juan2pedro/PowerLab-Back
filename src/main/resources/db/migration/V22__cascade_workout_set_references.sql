
-- ============================================================
-- V22: Borrar una serie no puede quedar bloqueado por lo que se
--      derivó de ella. El PR automático y la propuesta de subida de RM
--      desaparecen con la serie que los originó (el servicio recalcula
--      después el PR); los PR declarados no tienen serie y no se tocan.
--      El RM de referencia es una decisión del coach: se conserva y solo
--      pierde la trazabilidad a su origen.
-- ============================================================

alter table personal_record
    drop constraint fk_personal_record_source_set,
    add constraint fk_personal_record_source_set
        foreign key (source_set_id) references workout_set on delete cascade;

alter table reference_max_proposal
    drop constraint fk_rmp_source_set,
    add constraint fk_rmp_source_set
        foreign key (source_set_id) references workout_set on delete cascade;

alter table reference_max
    drop constraint fk_reference_max_origin_set,
    drop constraint fk_reference_max_origin_pr,
    add constraint fk_reference_max_origin_set
        foreign key (origin_set_id) references workout_set on delete set null,
    add constraint fk_reference_max_origin_pr
        foreign key (origin_pr_id) references personal_record on delete set null;
