package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.domain.*;
import com.jpmt.powerlab.models.dto.referencemax.ProposalApplyRequest;
import com.jpmt.powerlab.models.dto.referencemax.ReferenceMaxProposalResponse;
import com.jpmt.powerlab.models.dto.referencemax.ReferenceMaxRequest;
import com.jpmt.powerlab.models.dto.referencemax.ReferenceMaxResponse;
import com.jpmt.powerlab.repositories.ReferenceMaxProposalRepository;
import com.jpmt.powerlab.repositories.ReferenceMaxRepository;
import com.jpmt.powerlab.repositories.WorkoutSetRepository;
import com.jpmt.powerlab.security.CurrentUserProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReferenceMaxProposalServiceImplTest {

    private static final Long ATHLETE = 1L;
    private static final Long EXERCISE = 10L;
    private static final double THRESHOLD = 2.5;

    @Mock private ReferenceMaxProposalRepository repository;
    @Mock private ReferenceMaxRepository referenceMaxRepository;
    @Mock private WorkoutSetRepository workoutSetRepository;
    @Mock private MetricsCalculator metricsCalculator;
    @Mock private OneRepMaxProvider oneRepMaxProvider;
    @Mock private ReferenceMaxService referenceMaxService;
    @Mock private CurrentUserProvider currentUserProvider;

    private ReferenceMaxProposalServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ReferenceMaxProposalServiceImpl(repository, referenceMaxRepository, workoutSetRepository,
                metricsCalculator, oneRepMaxProvider, referenceMaxService, currentUserProvider, THRESHOLD);
    }

    private WorkoutSet set() {
        Exercise exercise = Exercise.builder().id(EXERCISE).baseName("Squat").mainPattern(MainPattern.SQUAT).build();
        WorkoutSession session = WorkoutSession.builder()
                .date(LocalDate.of(2026, 12, 1))
                .owner(User.builder().id(ATHLETE).build())
                .build();
        WorkoutEntry entry = WorkoutEntry.builder().exercise(exercise).session(session).build();
        return WorkoutSet.builder().weight(100.0).reps(1).workoutEntry(entry).build();
    }

    @Test
    void evaluate_createsPending_whenE1rmBeatsVigenteBeyondThreshold() {
        when(workoutSetRepository.findForMetrics(any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(set()));
        when(metricsCalculator.e1rm(any(), any(), any())).thenReturn(103.0);
        when(oneRepMaxProvider.referenceMax(eq(ATHLETE), eq(EXERCISE), any())).thenReturn(Optional.of(100.0));
        when(repository.findByUser_IdAndExercise_IdAndStatus(ATHLETE, EXERCISE, ProposalStatus.PENDING))
                .thenReturn(Optional.empty());

        service.evaluate(ATHLETE, EXERCISE);

        ArgumentCaptor<ReferenceMaxProposal> captor = ArgumentCaptor.forClass(ReferenceMaxProposal.class);
        verify(repository).save(captor.capture());
        ReferenceMaxProposal p = captor.getValue();
        assertEquals(103.0, p.getSuggestedKg());
        assertEquals(100.0, p.getCurrentReferenceKg());
        assertEquals(ProposalStatus.PENDING, p.getStatus());
    }

    @Test
    void evaluate_noProposal_whenNoVigenteReference() {
        when(workoutSetRepository.findForMetrics(any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(set()));
        when(metricsCalculator.e1rm(any(), any(), any())).thenReturn(103.0);
        when(oneRepMaxProvider.referenceMax(eq(ATHLETE), eq(EXERCISE), any())).thenReturn(Optional.empty());

        service.evaluate(ATHLETE, EXERCISE);

        verify(repository, never()).save(any());
    }

    @Test
    void evaluate_noProposal_whenWithinThreshold() {
        when(workoutSetRepository.findForMetrics(any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(set()));
        when(metricsCalculator.e1rm(any(), any(), any())).thenReturn(101.0);
        when(oneRepMaxProvider.referenceMax(eq(ATHLETE), eq(EXERCISE), any())).thenReturn(Optional.of(100.0));

        service.evaluate(ATHLETE, EXERCISE);

        verify(repository, never()).save(any());
    }

    @Test
    void apply_createsReferenceMaxAndMarksApplied() {
        ReferenceMaxProposal proposal = ReferenceMaxProposal.builder()
                .id(5L)
                .exercise(Exercise.builder().id(EXERCISE).baseName("Squat").build())
                .suggestedKg(103.0)
                .sourceSet(set())
                .status(ProposalStatus.PENDING)
                .build();
        when(repository.findByIdAndUser_Id(5L, ATHLETE)).thenReturn(Optional.of(proposal));
        when(referenceMaxService.set(eq(ATHLETE), eq(EXERCISE), any(ReferenceMaxRequest.class)))
                .thenReturn(new ReferenceMaxResponse(7L, EXERCISE, "Squat", 103.0,
                        LocalDate.now(), ReferenceMaxSource.PROPOSAL, null, OffsetDateTime.now()));
        when(referenceMaxRepository.getReferenceById(7L)).thenReturn(new ReferenceMax());
        when(currentUserProvider.currentUser()).thenReturn(User.builder().id(ATHLETE).build());
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ReferenceMaxProposalResponse response = service.apply(5L, ATHLETE, new ProposalApplyRequest(null, null));

        ArgumentCaptor<ReferenceMaxRequest> reqCaptor = ArgumentCaptor.forClass(ReferenceMaxRequest.class);
        verify(referenceMaxService).set(eq(ATHLETE), eq(EXERCISE), reqCaptor.capture());
        assertEquals(103.0, reqCaptor.getValue().valueKg()); // usa el sugerido por defecto
        assertEquals(ReferenceMaxSource.PROPOSAL, reqCaptor.getValue().source());
        assertEquals(ProposalStatus.APPLIED, response.status());
    }

    @Test
    void dismiss_marksDismissed_withoutTouchingReferenceMax() {
        ReferenceMaxProposal proposal = ReferenceMaxProposal.builder()
                .id(5L)
                .exercise(Exercise.builder().id(EXERCISE).baseName("Squat").build())
                .suggestedKg(103.0)
                .sourceSet(set())
                .status(ProposalStatus.PENDING)
                .build();
        when(repository.findByIdAndUser_Id(5L, ATHLETE)).thenReturn(Optional.of(proposal));
        when(currentUserProvider.currentUser()).thenReturn(User.builder().id(ATHLETE).build());
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ReferenceMaxProposalResponse response = service.dismiss(5L, ATHLETE);

        assertEquals(ProposalStatus.DISMISSED, response.status());
        verify(referenceMaxService, never()).set(any(), any(), any());
    }
}
