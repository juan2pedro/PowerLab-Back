package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.domain.Block;
import com.jpmt.powerlab.models.domain.PropagationMode;
import com.jpmt.powerlab.models.domain.TrainingSessionTemplate;
import com.jpmt.powerlab.models.domain.TrainingSetTemplate;
import com.jpmt.powerlab.repositories.TrainingSessionTemplateRepository;
import com.jpmt.powerlab.repositories.TrainingSetTemplateRepository;
import com.jpmt.powerlab.repositories.WorkoutSessionRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Propaga (in-place) los cambios del bloque maestro del coach a la copia que ejecuta un atleta.
 *
 * <p>A diferencia de {@link BlockCopier} (que crea una copia nueva), aqui se ACTUALIZA la copia
 * existente conservando los ids de las filas de dia: asi sobreviven los enlaces de historial
 * ({@code workout_session.training_session_template_id}, FK RESTRICT) y el puntero de {@code /next}.
 *
 * <p>Los dias se emparejan maestro<->copia por clave natural {@code (weekNumber, dayIndex)}:
 * <ul>
 *   <li>Dia del maestro sin equivalente en la copia: se anade.</li>
 *   <li>Dia emparejado: se refresca su prescripcion (dia + sets) si procede segun el modo.</li>
 *   <li>Dia de la copia que ya no existe en el maestro y no esta ejecutado: se elimina.</li>
 * </ul>
 * La diferencia entre {@link PropagationMode#FULL} y {@link PropagationMode#FUTURE_ONLY} es si los
 * dias YA ejecutados se re-prescriben. Un dia ejecutado nunca se borra (FK RESTRICT) y lo que el
 * atleta registro ({@code workout_set}) no se toca: solo cambia la plantilla/prescripcion.
 */
@Component
public class BlockPropagator {

    private final TrainingSessionTemplateRepository sessionTemplateRepository;
    private final TrainingSetTemplateRepository setTemplateRepository;
    private final WorkoutSessionRepository workoutSessionRepository;
    private final BlockCopier blockCopier;

    public BlockPropagator(TrainingSessionTemplateRepository sessionTemplateRepository,
                           TrainingSetTemplateRepository setTemplateRepository,
                           WorkoutSessionRepository workoutSessionRepository,
                           BlockCopier blockCopier) {
        this.sessionTemplateRepository = sessionTemplateRepository;
        this.setTemplateRepository = setTemplateRepository;
        this.workoutSessionRepository = workoutSessionRepository;
        this.blockCopier = blockCopier;
    }

    @Transactional
    public void propagate(Block source, Block assigned, Long athleteId, PropagationMode mode) {
        List<TrainingSessionTemplate> sourceDays =
                sessionTemplateRepository.findByBlock_IdOrderByWeekNumberAscDayIndexAsc(source.getId());
        List<TrainingSessionTemplate> copyDays =
                sessionTemplateRepository.findByBlock_IdOrderByWeekNumberAscDayIndexAsc(assigned.getId());

        Set<Long> executed = executedDayIds(athleteId, copyDays);
        Map<Long, TrainingSessionTemplate> copyByKey = indexByDayKey(copyDays);
        Set<Long> sourceKeys = new HashSet<>();

        // 1) Alta/actualizacion desde el maestro.
        for (TrainingSessionTemplate sourceDay : sourceDays) {
            long key = dayKey(sourceDay);
            sourceKeys.add(key);
            TrainingSessionTemplate copyDay = copyByKey.get(key);

            if (copyDay == null) {
                TrainingSessionTemplate newDay = sessionTemplateRepository.save(blockCopier.newDay(sourceDay, assigned));
                replaceSets(newDay, sourceDay);
                continue;
            }

            boolean isExecuted = executed.contains(copyDay.getId());
            if (mode == PropagationMode.FULL || !isExecuted) {
                copyDay.setConjugatedDayType(sourceDay.getConjugatedDayType());
                copyDay.setNotes(sourceDay.getNotes());
                sessionTemplateRepository.save(copyDay);
                replaceSets(copyDay, sourceDay);
            }
        }

        // 2) Baja de dias eliminados en el maestro (solo los no ejecutados; los ejecutados no se pueden borrar).
        for (TrainingSessionTemplate copyDay : copyDays) {
            if (!sourceKeys.contains(dayKey(copyDay)) && !executed.contains(copyDay.getId())) {
                setTemplateRepository.deleteAll(setTemplateRepository.findBySessionTemplateId(copyDay.getId()));
                sessionTemplateRepository.delete(copyDay);
            }
        }
    }

    /** Borra los sets de {@code targetDay} y los recrea desde {@code sourceDay}. */
    private void replaceSets(TrainingSessionTemplate targetDay, TrainingSessionTemplate sourceDay) {
        setTemplateRepository.deleteAll(setTemplateRepository.findBySessionTemplateId(targetDay.getId()));
        List<TrainingSetTemplate> fresh = setTemplateRepository.findBySessionTemplateId(sourceDay.getId()).stream()
                .map(sourceSet -> blockCopier.newSet(sourceSet, targetDay))
                .toList();
        setTemplateRepository.saveAll(fresh);
    }

    private Set<Long> executedDayIds(Long athleteId, List<TrainingSessionTemplate> copyDays) {
        if (copyDays.isEmpty()) {
            return Set.of();
        }
        List<Long> ids = copyDays.stream().map(TrainingSessionTemplate::getId).toList();
        return new HashSet<>(workoutSessionRepository.findExecutedTemplateIds(athleteId, ids));
    }

    private Map<Long, TrainingSessionTemplate> indexByDayKey(List<TrainingSessionTemplate> days) {
        Map<Long, TrainingSessionTemplate> byKey = new LinkedHashMap<>();
        for (TrainingSessionTemplate day : days) {
            byKey.putIfAbsent(dayKey(day), day);
        }
        return byKey;
    }

    /** Clave natural de un dia dentro del bloque: {@code (weekNumber, dayIndex)}. */
    private long dayKey(TrainingSessionTemplate day) {
        return (long) day.getWeekNumber() * 100 + day.getDayIndex();
    }
}
