package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.domain.*;
import com.jpmt.powerlab.services.PrescribedWeightResolver.ResolvedPrescription;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PrescribedWeightResolverImplTest {

    @Mock
    private OneRepMaxProvider oneRepMaxProvider;
    @Mock
    private CompLiftProvider compLiftProvider;
    @Mock
    private DailyTopProvider dailyTopProvider;

    @InjectMocks
    private PrescribedWeightResolverImpl resolver;

    private static final Long ATHLETE = 1L;
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 13);

    @Test
    void dailyTopResolvesBarWeightFromExecutedTopOfOwnSlot() {
        TrainingSetTemplate backoff = dailyTopSet(85.0, SlotCode.SQ1, null);
        WorkoutSession ctx = WorkoutSession.builder().build();
        // Sin referenceSlotCode: cae al slotCode propio (SQ1).
        when(dailyTopProvider.topKg(ctx, SlotCode.SQ1)).thenReturn(Optional.of(200.0));

        Map<Long, ResolvedPrescription> result = resolver.resolveAll(List.of(backoff), ATHLETE, TODAY, ctx);

        assertEquals(170.0, result.get(1L).weightKg());
        verifyNoInteractions(oneRepMaxProvider);
    }

    @Test
    void dailyTopPrefersExplicitReferenceSlot() {
        TrainingSetTemplate backoff = dailyTopSet(85.0, SlotCode.A1, SlotCode.SQ1);
        WorkoutSession ctx = WorkoutSession.builder().build();
        when(dailyTopProvider.topKg(ctx, SlotCode.SQ1)).thenReturn(Optional.of(200.0));

        Map<Long, ResolvedPrescription> result = resolver.resolveAll(List.of(backoff), ATHLETE, TODAY, ctx);

        assertEquals(170.0, result.get(1L).weightKg());
    }

    @Test
    void dailyTopFallsBackToOwnExerciseWhenSlotHasNoTop() {
        TrainingSetTemplate backoff = dailyTopSet(85.0, SlotCode.SQ1, null);
        backoff.setExercise(Exercise.builder().id(42L).build());
        WorkoutSession ctx = WorkoutSession.builder().build();
        when(dailyTopProvider.topKg(ctx, SlotCode.SQ1)).thenReturn(Optional.empty());
        when(dailyTopProvider.topKgByExercise(ctx, 42L)).thenReturn(Optional.of(200.0));

        Map<Long, ResolvedPrescription> result = resolver.resolveAll(List.of(backoff), ATHLETE, TODAY, ctx);

        assertEquals(170.0, result.get(1L).weightKg());
    }

    @Test
    void dailyTopUnresolvedWithoutExecutionContext() {
        TrainingSetTemplate backoff = dailyTopSet(85.0, SlotCode.SQ1, null);
        lenient().when(dailyTopProvider.topKg(any(), any())).thenReturn(Optional.empty());
        lenient().when(dailyTopProvider.topKgByExercise(any(), any())).thenReturn(Optional.empty());

        Map<Long, ResolvedPrescription> result = resolver.resolveAll(List.of(backoff), ATHLETE, TODAY);

        assertFalse(result.containsKey(1L));
    }

    private TrainingSetTemplate dailyTopSet(double pct, SlotCode ownSlot, SlotCode referenceSlot) {
        return TrainingSetTemplate.builder()
                .id(1L)
                .slotCode(ownSlot)
                .referenceSlotCode(referenceSlot)
                .targetIntensityType(IntensityType.PERCENTAGE_DIALY_TOP)
                .targetIntensityMin(pct)
                .build();
    }
}
