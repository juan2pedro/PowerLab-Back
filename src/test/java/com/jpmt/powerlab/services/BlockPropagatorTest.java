package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.domain.Block;
import com.jpmt.powerlab.models.domain.PropagationMode;
import com.jpmt.powerlab.models.domain.TrainingSessionTemplate;
import com.jpmt.powerlab.repositories.TrainingSessionTemplateRepository;
import com.jpmt.powerlab.repositories.TrainingSetTemplateRepository;
import com.jpmt.powerlab.repositories.WorkoutSessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BlockPropagatorTest {

    @Mock private TrainingSessionTemplateRepository sessionTemplateRepository;
    @Mock private TrainingSetTemplateRepository setTemplateRepository;
    @Mock private WorkoutSessionRepository workoutSessionRepository;
    @Mock private BlockCopier blockCopier;

    private BlockPropagator propagator;

    private static final Long ATHLETE_ID = 9L;
    private static final Long SOURCE_ID = 100L;
    private static final Long COPY_ID = 200L;

    private Block source;
    private Block assigned;

    private TrainingSessionTemplate srcW1D1, srcW1D2, srcW2D1;   // maestro
    private TrainingSessionTemplate copyW1D1, copyW1D2, copyW1D3; // copia del atleta

    @BeforeEach
    void setUp() {
        propagator = new BlockPropagator(sessionTemplateRepository, setTemplateRepository,
                workoutSessionRepository, blockCopier);

        source = Block.builder().id(SOURCE_ID).name("Peaking").build();
        assigned = Block.builder().id(COPY_ID).name("Peaking").build();

        srcW1D1 = day(301L, 1, 1);
        srcW1D2 = day(302L, 1, 2);
        srcW2D1 = day(303L, 2, 1);   // nuevo: no existe en la copia

        copyW1D1 = day(501L, 1, 1);  // emparejado y EJECUTADO
        copyW1D2 = day(502L, 1, 2);  // emparejado, no ejecutado
        copyW1D3 = day(503L, 1, 3);  // eliminado en el maestro, no ejecutado

        when(sessionTemplateRepository.findByBlock_IdOrderByWeekNumberAscDayIndexAsc(SOURCE_ID))
                .thenReturn(List.of(srcW1D1, srcW1D2, srcW2D1));
        when(sessionTemplateRepository.findByBlock_IdOrderByWeekNumberAscDayIndexAsc(COPY_ID))
                .thenReturn(List.of(copyW1D1, copyW1D2, copyW1D3));
        when(workoutSessionRepository.findExecutedTemplateIds(eq(ATHLETE_ID), any()))
                .thenReturn(List.of(501L)); // copyW1D1 ejecutado
        when(setTemplateRepository.findBySessionTemplateId(anyLong())).thenReturn(List.of());
        when(sessionTemplateRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(blockCopier.newDay(eq(srcW2D1), eq(assigned)))
                .thenReturn(day(777L, 2, 1));
    }

    private TrainingSessionTemplate day(Long id, int week, int dayIndex) {
        return TrainingSessionTemplate.builder().id(id).weekNumber(week).dayIndex(dayIndex).build();
    }

    @Test
    void futureOnly_skipsExecutedDay_syncsRest_addsNew_removesDeleted() {
        propagator.propagate(source, assigned, ATHLETE_ID, PropagationMode.FUTURE_ONLY);

        // Dia ejecutado: NO se re-prescribe ni se borra.
        verify(sessionTemplateRepository, never()).save(copyW1D1);
        verify(sessionTemplateRepository, never()).delete(copyW1D1);
        // Dia no ejecutado emparejado: se re-prescribe.
        verify(sessionTemplateRepository).save(copyW1D2);
        // Dia nuevo del maestro: se da de alta.
        verify(blockCopier).newDay(srcW2D1, assigned);
        // Dia eliminado en el maestro (no ejecutado): se borra.
        verify(sessionTemplateRepository).delete(copyW1D3);
    }

    @Test
    void full_alsoReprescribesExecutedDay() {
        propagator.propagate(source, assigned, ATHLETE_ID, PropagationMode.FULL);

        // En FULL el dia ejecutado SI se re-prescribe...
        verify(sessionTemplateRepository).save(copyW1D1);
        // ...pero nunca se borra (FK RESTRICT).
        verify(sessionTemplateRepository, never()).delete(copyW1D1);
        verify(sessionTemplateRepository).save(copyW1D2);
        verify(sessionTemplateRepository).delete(copyW1D3);
    }
}
