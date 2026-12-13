package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.domain.*;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class DailyTopProviderImpl implements DailyTopProvider {

    @Override
    public Optional<Double> topKg(WorkoutSession session, SlotCode referenceSlotCode) {
        if (session == null || referenceSlotCode == null) {
            return Optional.empty();
        }
        return maxWeight(session, entry -> slotOf(entry) == referenceSlotCode);
    }

    @Override
    public Optional<Double> topKgByExercise(WorkoutSession session, Long exerciseId) {
        if (session == null || exerciseId == null) {
            return Optional.empty();
        }
        return maxWeight(session, entry -> entry.getExercise() != null
                && exerciseId.equals(entry.getExercise().getId()));
    }

    /** Peso máximo ejecutado entre los entries que cumplen el filtro. */
    private Optional<Double> maxWeight(WorkoutSession session, java.util.function.Predicate<WorkoutEntry> entryFilter) {
        return session.getEntries().stream()
                .filter(entryFilter)
                .flatMap(entry -> entry.getSets().stream())
                .map(WorkoutSet::getWeight)
                .filter(java.util.Objects::nonNull)
                .max(Double::compareTo);
    }

    /** Slot del que proviene la serie ejecutada, a través de la plantilla que la originó. */
    private SlotCode slotOf(WorkoutEntry entry) {
        TrainingSetTemplate source = entry.getSourceTemplate();
        return source == null ? null : source.getSlotCode();
    }
}
