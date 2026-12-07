package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.domain.*;
import com.jpmt.powerlab.repositories.ExerciseRepository;
import com.jpmt.powerlab.repositories.PersonalRecordRepository;
import com.jpmt.powerlab.repositories.UserRepository;
import com.jpmt.powerlab.repositories.WorkoutSetRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PersonalRecordServiceImplTest {

    private static final Long ATHLETE = 1L;
    private static final Long EXERCISE = 10L;

    @Mock private PersonalRecordRepository repository;
    @Mock private WorkoutSetRepository workoutSetRepository;
    @Mock private ExerciseRepository exerciseRepository;
    @Mock private UserRepository userRepository;
    @Mock private MetricsCalculator metricsCalculator;
    @Mock private ReferenceMaxService referenceMaxService;

    private PersonalRecordServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new PersonalRecordServiceImpl(repository, workoutSetRepository, exerciseRepository,
                userRepository, metricsCalculator, referenceMaxService);
    }

    private WorkoutSet set(double weight, int reps) {
        Exercise exercise = Exercise.builder().id(EXERCISE).baseName("Squat").mainPattern(MainPattern.SQUAT).build();
        WorkoutSession session = WorkoutSession.builder()
                .date(LocalDate.of(2026, 12, 1))
                .owner(User.builder().id(ATHLETE).build())
                .build();
        WorkoutEntry entry = WorkoutEntry.builder().exercise(exercise).session(session).build();
        return WorkoutSet.builder().weight(weight).reps(reps).workoutEntry(entry).build();
    }

    @Test
    void evaluate_insertsPr_whenE1rmBeatsStored() {
        WorkoutSet candidate = set(102.5, 1);
        when(workoutSetRepository.findForMetrics(any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(candidate));
        when(metricsCalculator.isValidLift(any())).thenReturn(true);
        when(metricsCalculator.e1rm(eq(candidate), any(), any())).thenReturn(102.5);
        when(repository.findByUser_IdAndExercise_IdOrderByDateDescIdDesc(ATHLETE, EXERCISE))
                .thenReturn(List.of());
        when(userRepository.getReferenceById(ATHLETE)).thenReturn(User.builder().id(ATHLETE).build());

        service.evaluate(ATHLETE, EXERCISE);

        ArgumentCaptor<PersonalRecord> captor = ArgumentCaptor.forClass(PersonalRecord.class);
        verify(repository).save(captor.capture());
        PersonalRecord pr = captor.getValue();
        assertEquals(102.5, pr.getWeight());
        assertEquals(PrContext.FREE_TRAINING, pr.getContext());
        assertNotNull(pr.getSourceSet());
    }

    @Test
    void evaluate_insertsPr_whenHigherRepSetBeatsSingleByE1rm() {
        // 3x95 (e1RM 104) bate a un PR previo de 1x100 (e1RM 100): el peso crudo no lo captaría.
        WorkoutSet tripleAt95 = set(95.0, 3);
        WorkoutSet storedSingleAt100 = set(100.0, 1);
        when(workoutSetRepository.findForMetrics(any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(tripleAt95));
        when(metricsCalculator.isValidLift(any())).thenReturn(true);
        when(metricsCalculator.e1rm(eq(tripleAt95), any(), any())).thenReturn(104.0);
        when(metricsCalculator.e1rm(eq(storedSingleAt100), any(), any())).thenReturn(100.0);
        when(repository.findByUser_IdAndExercise_IdOrderByDateDescIdDesc(ATHLETE, EXERCISE))
                .thenReturn(List.of(PersonalRecord.builder().weight(100.0).sourceSet(storedSingleAt100).build()));
        when(userRepository.getReferenceById(ATHLETE)).thenReturn(User.builder().id(ATHLETE).build());

        service.evaluate(ATHLETE, EXERCISE);

        ArgumentCaptor<PersonalRecord> captor = ArgumentCaptor.forClass(PersonalRecord.class);
        verify(repository).save(captor.capture());
        assertEquals(95.0, captor.getValue().getWeight()); // guarda la serie real (95x3), no el e1RM
    }

    @Test
    void evaluate_noInsert_whenE1rmNotBeaten() {
        WorkoutSet candidate = set(100.0, 1);
        WorkoutSet storedSource = set(95.0, 3);
        when(workoutSetRepository.findForMetrics(any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(candidate));
        when(metricsCalculator.isValidLift(any())).thenReturn(true);
        when(metricsCalculator.e1rm(eq(candidate), any(), any())).thenReturn(100.0);
        when(metricsCalculator.e1rm(eq(storedSource), any(), any())).thenReturn(104.0);
        when(repository.findByUser_IdAndExercise_IdOrderByDateDescIdDesc(ATHLETE, EXERCISE))
                .thenReturn(List.of(PersonalRecord.builder().weight(95.0).sourceSet(storedSource).build()));

        service.evaluate(ATHLETE, EXERCISE);

        verify(repository, never()).save(any());
    }

    @Test
    void evaluate_noInsert_whenNoValidLift() {
        when(workoutSetRepository.findForMetrics(any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(set(102.5, 1)));
        when(metricsCalculator.isValidLift(any())).thenReturn(false);

        service.evaluate(ATHLETE, EXERCISE);

        verify(repository, never()).save(any());
    }
}
