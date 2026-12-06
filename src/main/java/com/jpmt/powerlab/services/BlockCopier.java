package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.domain.*;
import com.jpmt.powerlab.repositories.BlockRepository;
import com.jpmt.powerlab.repositories.TrainingSessionTemplateRepository;
import com.jpmt.powerlab.repositories.TrainingSetTemplateRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Copia profunda de un {@link Block} (dias + sets) a una instancia nueva propiedad de otro usuario.
 *
 * <p>Es el corazon del <em>copy-on-assign</em>: el bloque maestro del coach y la copia que ejecuta el
 * atleta quedan totalmente desacoplados, de modo que editar el maestro no muta la copia en curso.
 *
 * <p>Reglas: se crean entidades NUEVAS (nunca se reusan ni se copian ids del origen). Los
 * {@code Exercise} son globales/compartidos, asi que las referencias a {@code exercise} y
 * {@code referenceExercise} se reutilizan (no se copian). La coleccion {@code prescribedGear} se
 * copia a un {@link EnumSet} nuevo para no compartir estado mutable con el origen.
 */
@Component
public class BlockCopier {

    private final BlockRepository blockRepository;
    private final TrainingSessionTemplateRepository sessionTemplateRepository;
    private final TrainingSetTemplateRepository setTemplateRepository;

    public BlockCopier(BlockRepository blockRepository,
                       TrainingSessionTemplateRepository sessionTemplateRepository,
                       TrainingSetTemplateRepository setTemplateRepository) {
        this.blockRepository = blockRepository;
        this.sessionTemplateRepository = sessionTemplateRepository;
        this.setTemplateRepository = setTemplateRepository;
    }

    /**
     * Copia {@code source} y todo su arbol a un bloque nuevo cuyo owner es {@code newOwner}.
     *
     * @return el bloque copia ya persistido.
     */
    @Transactional
    public Block deepCopy(Block source, User newOwner) {
        Block copy = Block.builder()
                .name(source.getName())
                .notes(source.getNotes())
                .owner(newOwner)
                .build();
        blockRepository.save(copy);

        List<TrainingSessionTemplate> sourceSessions =
                sessionTemplateRepository.findByBlock_IdOrderByWeekNumberAscDayIndexAsc(source.getId());
        if (sourceSessions.isEmpty()) {
            return copy;
        }

        Map<Long, TrainingSessionTemplate> sessionBySourceId = new HashMap<>();
        for (TrainingSessionTemplate sourceSession : sourceSessions) {
            TrainingSessionTemplate sessionCopy = TrainingSessionTemplate.builder()
                    .block(copy)
                    .weekNumber(sourceSession.getWeekNumber())
                    .dayIndex(sourceSession.getDayIndex())
                    .conjugatedDayType(sourceSession.getConjugatedDayType())
                    .notes(sourceSession.getNotes())
                    .build();
            sessionBySourceId.put(sourceSession.getId(), sessionCopy);
        }
        sessionTemplateRepository.saveAll(sessionBySourceId.values());

        List<TrainingSetTemplate> sourceSets =
                setTemplateRepository.findBySessionTemplate_IdIn(sessionBySourceId.keySet());
        List<TrainingSetTemplate> setCopies = sourceSets.stream()
                .map(sourceSet -> copySet(sourceSet, sessionBySourceId.get(sourceSet.getSessionTemplate().getId())))
                .toList();
        setTemplateRepository.saveAll(setCopies);

        return copy;
    }

    private TrainingSetTemplate copySet(TrainingSetTemplate source, TrainingSessionTemplate sessionCopy) {
        return TrainingSetTemplate.builder()
                .sessionTemplate(sessionCopy)
                .exercise(source.getExercise())
                .referenceExercise(source.getReferenceExercise())
                .slotCode(source.getSlotCode())
                .referenceSlotCode(source.getReferenceSlotCode())
                .referenceSource(source.getReferenceSource())
                .displayOrder(source.getDisplayOrder())
                .targetSets(source.getTargetSets())
                .targetRepsMin(source.getTargetRepsMin())
                .targetRepsMax(source.getTargetRepsMax())
                .amrap(source.getAmrap())
                .targetWeight(source.getTargetWeight())
                .targetIntensityType(source.getTargetIntensityType())
                .targetIntensityMin(source.getTargetIntensityMin())
                .targetIntensityMax(source.getTargetIntensityMax())
                .targetResistanceMinPct(source.getTargetResistanceMinPct())
                .targetResistanceMaxPct(source.getTargetResistanceMaxPct())
                .tempo(source.getTempo())
                .prescribedGearClass(source.getPrescribedGearClass())
                .prescribedGear(copyGear(source.getPrescribedGear()))
                .rest(source.getRest())
                .notes(source.getNotes())
                .build();
    }

    private java.util.Set<SupportGear> copyGear(java.util.Set<SupportGear> gear) {
        return (gear == null || gear.isEmpty())
                ? EnumSet.noneOf(SupportGear.class)
                : EnumSet.copyOf(gear);
    }
}
