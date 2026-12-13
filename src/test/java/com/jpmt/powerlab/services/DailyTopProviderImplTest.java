package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.domain.*;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DailyTopProviderImplTest {

    private final DailyTopProviderImpl provider = new DailyTopProviderImpl();

    @Test
    void returnsHeaviestExecutedWeightOfTheReferenceSlot() {
        WorkoutSession session = WorkoutSession.builder()
                .entries(List.of(entry(SlotCode.SQ1, set(60.0), set(120.0), set(100.0))))
                .build();

        Optional<Double> top = provider.topKg(session, SlotCode.SQ1);

        assertEquals(Optional.of(120.0), top);
    }

    @Test
    void ignoresOtherSlots() {
        WorkoutSession session = WorkoutSession.builder()
                .entries(List.of(
                        entry(SlotCode.SQ1, set(120.0)),
                        entry(SlotCode.BP1, set(200.0))))
                .build();

        assertEquals(Optional.of(120.0), provider.topKg(session, SlotCode.SQ1));
    }

    @Test
    void emptyWhenSlotNotExecutedYet() {
        WorkoutSession session = WorkoutSession.builder()
                .entries(List.of(entry(SlotCode.BP1, set(200.0))))
                .build();

        assertTrue(provider.topKg(session, SlotCode.SQ1).isEmpty());
    }

    @Test
    void emptyWhenNoReferenceSlot() {
        WorkoutSession session = WorkoutSession.builder()
                .entries(List.of(entry(SlotCode.SQ1, set(120.0))))
                .build();

        assertTrue(provider.topKg(session, null).isEmpty());
    }

    @Test
    void emptyWhenNoSession() {
        assertTrue(provider.topKg(null, SlotCode.SQ1).isEmpty());
    }

    @Test
    void byExerciseReturnsHeaviestExecutedWeightOfThatExercise() {
        WorkoutSession session = WorkoutSession.builder()
                .entries(List.of(
                        exerciseEntry(42L, set(100.0), set(140.0)),
                        exerciseEntry(99L, set(200.0))))
                .build();

        assertEquals(Optional.of(140.0), provider.topKgByExercise(session, 42L));
    }

    @Test
    void byExerciseEmptyWhenNotExecutedOrNoExercise() {
        WorkoutSession session = WorkoutSession.builder()
                .entries(List.of(exerciseEntry(99L, set(200.0))))
                .build();

        assertTrue(provider.topKgByExercise(session, 42L).isEmpty());
        assertTrue(provider.topKgByExercise(session, null).isEmpty());
        assertTrue(provider.topKgByExercise(null, 42L).isEmpty());
    }

    private WorkoutEntry entry(SlotCode slot, WorkoutSet... sets) {
        return WorkoutEntry.builder()
                .sourceTemplate(TrainingSetTemplate.builder().slotCode(slot).build())
                .sets(new LinkedHashSet<>(Set.of(sets)))
                .build();
    }

    private WorkoutEntry exerciseEntry(Long exerciseId, WorkoutSet... sets) {
        return WorkoutEntry.builder()
                .exercise(Exercise.builder().id(exerciseId).build())
                .sets(new LinkedHashSet<>(Set.of(sets)))
                .build();
    }

    private WorkoutSet set(Double weight) {
        return WorkoutSet.builder().reps(1).weight(weight).type(SetType.WORKING).build();
    }
}
