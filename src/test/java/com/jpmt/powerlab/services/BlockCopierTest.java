package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.domain.*;
import com.jpmt.powerlab.repositories.BlockRepository;
import com.jpmt.powerlab.repositories.TrainingSessionTemplateRepository;
import com.jpmt.powerlab.repositories.TrainingSetTemplateRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BlockCopierTest {

    @Mock
    private BlockRepository blockRepository;
    @Mock
    private TrainingSessionTemplateRepository sessionTemplateRepository;
    @Mock
    private TrainingSetTemplateRepository setTemplateRepository;

    @InjectMocks
    private BlockCopier blockCopier;

    @Test
    void deepCopy_createsIndependentCopyOwnedByAthlete_leavingSourceIntact() {
        User coach = User.builder().id(1L).username("coach").build();
        User athlete = User.builder().id(9L).username("athlete").build();

        Block source = Block.builder().id(100L).name("Peaking").notes("master").owner(coach).build();

        TrainingSessionTemplate sourceDay = TrainingSessionTemplate.builder()
                .id(500L)
                .block(source)
                .weekNumber(1)
                .dayIndex(1)
                .conjugatedDayType(ConjugatedDayType.ME_LOWER)
                .notes("day notes")
                .build();

        Exercise squat = Exercise.builder().id(7L).build();
        TrainingSetTemplate sourceSet = TrainingSetTemplate.builder()
                .id(900L)
                .sessionTemplate(sourceDay)
                .exercise(squat)
                .displayOrder(1)
                .targetSets(5)
                .targetRepsMin(3)
                .targetRepsMax(3)
                .targetIntensityType(IntensityType.RPE)
                .targetIntensityMin(7.0)
                .targetIntensityMax(8.0)
                .notes("comp squat")
                .build();

        when(sessionTemplateRepository.findByBlock_IdOrderByWeekNumberAscDayIndexAsc(100L))
                .thenReturn(List.of(sourceDay));
        when(setTemplateRepository.findBySessionTemplate_IdIn(any())).thenReturn(List.of(sourceSet));

        Block copy = blockCopier.deepCopy(source, athlete);

        // La copia es una instancia nueva, propiedad del atleta, con los datos del maestro.
        assertNotSame(source, copy);
        assertNull(copy.getId());
        assertEquals("Peaking", copy.getName());
        assertEquals(athlete, copy.getOwner());

        // El maestro no se toca.
        assertEquals(100L, source.getId());
        assertEquals(coach, source.getOwner());

        // Dia copiado: nuevo, colgando de la copia, con mismos datos y sin id.
        ArgumentCaptor<Iterable<TrainingSessionTemplate>> daysCaptor = ArgumentCaptor.forClass(Iterable.class);
        org.mockito.Mockito.verify(sessionTemplateRepository).saveAll(daysCaptor.capture());
        TrainingSessionTemplate dayCopy = daysCaptor.getValue().iterator().next();
        assertNotSame(sourceDay, dayCopy);
        assertNull(dayCopy.getId());
        assertSame(copy, dayCopy.getBlock());
        assertEquals(1, dayCopy.getWeekNumber());
        assertEquals(ConjugatedDayType.ME_LOWER, dayCopy.getConjugatedDayType());

        // Set copiado: nuevo, colgando del dia copiado, mismos targets y MISMA referencia de ejercicio.
        ArgumentCaptor<Iterable<TrainingSetTemplate>> setsCaptor = ArgumentCaptor.forClass(Iterable.class);
        org.mockito.Mockito.verify(setTemplateRepository).saveAll(setsCaptor.capture());
        TrainingSetTemplate setCopy = setsCaptor.getValue().iterator().next();
        assertNotSame(sourceSet, setCopy);
        assertNull(setCopy.getId());
        assertSame(dayCopy, setCopy.getSessionTemplate());
        assertSame(squat, setCopy.getExercise());
        assertEquals(5, setCopy.getTargetSets());
        assertEquals(8.0, setCopy.getTargetIntensityMax());
        // La coleccion de gear no se comparte con el origen.
        assertNotSame(sourceSet.getPrescribedGear(), setCopy.getPrescribedGear());
    }

    @Test
    void deepCopy_blockWithNoDays_returnsEmptyCopy() {
        User athlete = User.builder().id(9L).build();
        Block source = Block.builder().id(100L).name("Empty").owner(User.builder().id(1L).build()).build();
        when(sessionTemplateRepository.findByBlock_IdOrderByWeekNumberAscDayIndexAsc(100L))
                .thenReturn(List.of());

        Block copy = blockCopier.deepCopy(source, athlete);

        assertEquals("Empty", copy.getName());
        assertEquals(athlete, copy.getOwner());
        org.mockito.Mockito.verify(setTemplateRepository, org.mockito.Mockito.never()).saveAll(any());
    }
}
