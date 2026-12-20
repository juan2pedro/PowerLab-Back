-- Variantes que se pueden competir en powerlifting. Solo ellas se ofrecen como levantamiento de
-- competicion: por atributos no se distinguen de un peso muerto rumano o una banca con pausa.
alter table exercise add column competition_lift boolean not null default false;

create temporary table competition_variant (
    base_name    varchar(100),
    main_pattern varchar(30),
    setup        varchar(30),
    stance       varchar(30),
    grip         varchar(30)
) on commit drop;

-- El semi sumo no tiene stance propio: se distingue por el nombre.
insert into competition_variant (base_name, main_pattern, setup, stance, grip) values
    ('Sentadilla Low Bar',              'SQUAT',    'LOWBAR',   'MEDIUM',       'PRONATED'),
    ('Sentadilla High Bar',             'SQUAT',    'HIGHBAR',  'MEDIUM',       'PRONATED'),
    ('Bench Press',                     'BENCH',    'STANDARD', 'MEDIUM',       'MEDIUM'),
    ('Close Grip Bench Press',          'BENCH',    'STANDARD', 'MEDIUM',       'CLOSE'),
    ('Wide Grip Bench Press',           'BENCH',    'STANDARD', 'MEDIUM',       'WIDE'),
    ('Peso Muerto Convencional',        'DEADLIFT', 'STANDARD', 'CONVENTIONAL', 'MIXED'),
    ('Peso Muerto Convencional Prono',  'DEADLIFT', 'STANDARD', 'CONVENTIONAL', 'PRONATED'),
    ('Peso Muerto Convencional Supino', 'DEADLIFT', 'STANDARD', 'CONVENTIONAL', 'SUPINATED'),
    ('Peso Muerto Convencional Hook',   'DEADLIFT', 'STANDARD', 'CONVENTIONAL', 'HOOK'),
    ('Peso Muerto Sumo',                'DEADLIFT', 'STANDARD', 'SUMO',         'MIXED'),
    ('Peso Muerto Sumo Prono',          'DEADLIFT', 'STANDARD', 'SUMO',         'PRONATED'),
    ('Peso Muerto Sumo Supino',         'DEADLIFT', 'STANDARD', 'SUMO',         'SUPINATED'),
    ('Peso Muerto Sumo Hook',           'DEADLIFT', 'STANDARD', 'SUMO',         'HOOK'),
    ('Peso Muerto Semi Sumo',           'DEADLIFT', 'STANDARD', 'SUMO',         'MIXED'),
    ('Peso Muerto Semi Sumo Prono',     'DEADLIFT', 'STANDARD', 'SUMO',         'PRONATED'),
    ('Peso Muerto Semi Sumo Supino',    'DEADLIFT', 'STANDARD', 'SUMO',         'SUPINATED'),
    ('Peso Muerto Semi Sumo Hook',      'DEADLIFT', 'STANDARD', 'SUMO',         'HOOK');

insert into exercise (base_name, main_pattern, implement, setup, stance, grip, height_mode,
                      accommodating_resistance, unilateral, measurement_type, load_mode)
select v.base_name, v.main_pattern, 'BARBELL', v.setup, v.stance, v.grip, 'NONE',
       'NONE', false, 'REPS', 'EXTERNAL'
from competition_variant v
where not exists (select 1
                  from exercise e
                  where e.main_pattern = v.main_pattern
                    and lower(e.base_name) = lower(v.base_name));

update exercise e
set competition_lift = true
from competition_variant v
where e.main_pattern = v.main_pattern
  and lower(e.base_name) = lower(v.base_name);
