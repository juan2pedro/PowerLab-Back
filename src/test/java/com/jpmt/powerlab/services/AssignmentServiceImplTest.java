package com.jpmt.powerlab.services;

import com.jpmt.powerlab.exceptions.BadRequestException;
import com.jpmt.powerlab.exceptions.ResourceNotFoundException;
import com.jpmt.powerlab.models.domain.*;
import com.jpmt.powerlab.models.dto.assignment.AssignmentRequest;
import com.jpmt.powerlab.models.dto.assignment.AssignmentResponse;
import com.jpmt.powerlab.models.dto.assignment.NextWorkoutResponse;
import com.jpmt.powerlab.repositories.*;
import com.jpmt.powerlab.security.CurrentUserProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AssignmentServiceImplTest {

    @Mock private BlockAssignmentRepository assignmentRepository;
    @Mock private BlockRepository blockRepository;
    @Mock private UserRepository userRepository;
    @Mock private TrainingSessionTemplateRepository sessionTemplateRepository;
    @Mock private WorkoutSessionRepository workoutSessionRepository;
    @Mock private BlockCopier blockCopier;
    @Mock private BlockPropagator blockPropagator;
    @Mock private AuthorizationService authorizationService;
    @Mock private CurrentUserProvider currentUserProvider;

    @InjectMocks
    private AssignmentServiceImpl assignmentService;

    private static final Long COACH_ID = 1L;
    private static final Long ATHLETE_ID = 9L;

    private User coach() { return User.builder().id(COACH_ID).username("coach").build(); }
    private User athlete() { return User.builder().id(ATHLETE_ID).username("athlete").build(); }

    @Test
    void assign_happyPath_copiesBlockAndCreatesActiveAssignment() {
        Block source = Block.builder().id(100L).name("Peaking").owner(coach()).build();
        Block copy = Block.builder().id(200L).name("Peaking").owner(athlete()).build();

        when(currentUserProvider.currentUser()).thenReturn(coach());
        when(blockRepository.findByIdAndOwner_Id(100L, COACH_ID)).thenReturn(Optional.of(source));
        when(assignmentRepository.existsByAthlete_IdAndStatusIn(eq(ATHLETE_ID), any())).thenReturn(false);
        when(userRepository.findById(ATHLETE_ID)).thenReturn(Optional.of(athlete()));
        when(blockCopier.deepCopy(eq(source), any())).thenReturn(copy);
        when(assignmentRepository.save(any(BlockAssignment.class))).thenAnswer(inv -> inv.getArgument(0));

        AssignmentResponse response = assignmentService.assign(
                new AssignmentRequest(100L, ATHLETE_ID, null, null));

        verify(authorizationService).assertActiveCoachOf(ATHLETE_ID);
        verify(blockCopier).deepCopy(eq(source), any());
        assertEquals(AssignmentStatus.ACTIVE, response.status());
        assertEquals(200L, response.assignedBlockId());
        assertEquals(100L, response.sourceBlockId());
        assertEquals(1, response.startWeek());
    }

    @Test
    void assign_sourceBlockNotOwnedByCoach_throwsNotFound() {
        when(currentUserProvider.currentUser()).thenReturn(coach());
        when(blockRepository.findByIdAndOwner_Id(100L, COACH_ID)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> assignmentService.assign(
                new AssignmentRequest(100L, ATHLETE_ID, null, null)));
        verify(blockCopier, never()).deepCopy(any(), any());
    }

    @Test
    void assign_athleteAlreadyHasLiveAssignment_throwsBadRequest() {
        Block source = Block.builder().id(100L).name("Peaking").owner(coach()).build();
        when(currentUserProvider.currentUser()).thenReturn(coach());
        when(blockRepository.findByIdAndOwner_Id(100L, COACH_ID)).thenReturn(Optional.of(source));
        when(assignmentRepository.existsByAthlete_IdAndStatusIn(eq(ATHLETE_ID), any())).thenReturn(true);

        assertThrows(BadRequestException.class, () -> assignmentService.assign(
                new AssignmentRequest(100L, ATHLETE_ID, null, null)));
        verify(blockCopier, never()).deepCopy(any(), any());
    }

    @Test
    void nextWorkout_returnsFirstNonExecutedDayInOrder() {
        Block assigned = Block.builder().id(200L).name("Peaking").owner(athlete()).build();
        BlockAssignment assignment = BlockAssignment.builder()
                .id(50L).assignedBlock(assigned).athlete(athlete()).assignedBy(coach())
                .startWeek(1).status(AssignmentStatus.ACTIVE).build();

        TrainingSessionTemplate day1 = TrainingSessionTemplate.builder()
                .id(501L).block(assigned).weekNumber(1).dayIndex(1)
                .conjugatedDayType(ConjugatedDayType.ME_LOWER).build();
        TrainingSessionTemplate day2 = TrainingSessionTemplate.builder()
                .id(502L).block(assigned).weekNumber(1).dayIndex(2)
                .conjugatedDayType(ConjugatedDayType.DE_LOWER).build();

        when(authorizationService.resolveReadableAthlete(null)).thenReturn(ATHLETE_ID);
        when(assignmentRepository.findByAthlete_IdAndStatus(ATHLETE_ID, AssignmentStatus.ACTIVE))
                .thenReturn(Optional.of(assignment));
        when(sessionTemplateRepository.findByBlock_IdOrderByWeekNumberAscDayIndexAsc(200L))
                .thenReturn(List.of(day1, day2));
        // day1 ya ejecutado -> siguiente es day2.
        when(workoutSessionRepository.findExecutedTemplateIds(eq(ATHLETE_ID), any()))
                .thenReturn(List.of(501L));

        Optional<NextWorkoutResponse> next = assignmentService.nextWorkout(null);

        assertTrue(next.isPresent());
        assertEquals(502L, next.get().templateId());
        assertEquals(2, next.get().dayIndex());
        assertEquals(50L, next.get().assignmentId());
    }

    @Test
    void nextWorkout_allDaysExecuted_returnsEmpty() {
        Block assigned = Block.builder().id(200L).name("Peaking").owner(athlete()).build();
        BlockAssignment assignment = BlockAssignment.builder()
                .id(50L).assignedBlock(assigned).athlete(athlete()).assignedBy(coach())
                .startWeek(1).status(AssignmentStatus.ACTIVE).build();
        TrainingSessionTemplate day1 = TrainingSessionTemplate.builder()
                .id(501L).block(assigned).weekNumber(1).dayIndex(1).build();

        when(authorizationService.resolveReadableAthlete(null)).thenReturn(ATHLETE_ID);
        when(assignmentRepository.findByAthlete_IdAndStatus(ATHLETE_ID, AssignmentStatus.ACTIVE))
                .thenReturn(Optional.of(assignment));
        when(sessionTemplateRepository.findByBlock_IdOrderByWeekNumberAscDayIndexAsc(200L))
                .thenReturn(List.of(day1));
        when(workoutSessionRepository.findExecutedTemplateIds(eq(ATHLETE_ID), any()))
                .thenReturn(List.of(501L));

        assertTrue(assignmentService.nextWorkout(null).isEmpty());
    }

    @Test
    void nextWorkout_noActiveAssignment_returnsEmpty() {
        when(authorizationService.resolveReadableAthlete(null)).thenReturn(ATHLETE_ID);
        when(assignmentRepository.findByAthlete_IdAndStatus(ATHLETE_ID, AssignmentStatus.ACTIVE))
                .thenReturn(Optional.empty());

        assertTrue(assignmentService.nextWorkout(null).isEmpty());
        verify(sessionTemplateRepository, never()).findByBlock_IdOrderByWeekNumberAscDayIndexAsc(anyLong());
    }

    @Test
    void completeActiveAssignmentIfFinished_allDaysExecuted_marksCompleted() {
        Block assigned = Block.builder().id(200L).name("Peaking").owner(athlete()).build();
        BlockAssignment assignment = BlockAssignment.builder()
                .id(50L).assignedBlock(assigned).athlete(athlete()).assignedBy(coach())
                .startWeek(1).status(AssignmentStatus.ACTIVE).build();
        TrainingSessionTemplate day1 = TrainingSessionTemplate.builder()
                .id(501L).block(assigned).weekNumber(1).dayIndex(1).build();

        when(assignmentRepository.findByAthlete_IdAndStatus(ATHLETE_ID, AssignmentStatus.ACTIVE))
                .thenReturn(Optional.of(assignment));
        when(sessionTemplateRepository.findByBlock_IdOrderByWeekNumberAscDayIndexAsc(200L))
                .thenReturn(List.of(day1));
        when(workoutSessionRepository.findExecutedTemplateIds(eq(ATHLETE_ID), any()))
                .thenReturn(List.of(501L));

        assignmentService.completeActiveAssignmentIfFinished(ATHLETE_ID);

        assertEquals(AssignmentStatus.COMPLETED, assignment.getStatus());
        verify(assignmentRepository).save(assignment);
    }

    @Test
    void completeActiveAssignmentIfFinished_pendingDay_staysActive() {
        Block assigned = Block.builder().id(200L).name("Peaking").owner(athlete()).build();
        BlockAssignment assignment = BlockAssignment.builder()
                .id(50L).assignedBlock(assigned).athlete(athlete()).assignedBy(coach())
                .startWeek(1).status(AssignmentStatus.ACTIVE).build();
        TrainingSessionTemplate day1 = TrainingSessionTemplate.builder()
                .id(501L).block(assigned).weekNumber(1).dayIndex(1).build();

        when(assignmentRepository.findByAthlete_IdAndStatus(ATHLETE_ID, AssignmentStatus.ACTIVE))
                .thenReturn(Optional.of(assignment));
        when(sessionTemplateRepository.findByBlock_IdOrderByWeekNumberAscDayIndexAsc(200L))
                .thenReturn(List.of(day1));
        when(workoutSessionRepository.findExecutedTemplateIds(eq(ATHLETE_ID), any()))
                .thenReturn(List.of());

        assignmentService.completeActiveAssignmentIfFinished(ATHLETE_ID);

        assertEquals(AssignmentStatus.ACTIVE, assignment.getStatus());
        verify(assignmentRepository, never()).save(any());
    }

    @Test
    void listForAthlete_pendingChanges_whenMasterEditedAfterLastPropagation() {
        java.time.OffsetDateTime propagated = java.time.OffsetDateTime.now().minusDays(2);
        Block source = Block.builder().id(100L).name("Peaking").owner(coach())
                .contentUpdatedAt(propagated.plusDays(1)).build();
        Block assigned = Block.builder().id(200L).owner(athlete()).build();
        BlockAssignment assignment = BlockAssignment.builder()
                .id(50L).sourceBlock(source).assignedBlock(assigned)
                .athlete(athlete()).assignedBy(coach()).status(AssignmentStatus.ACTIVE)
                .lastPropagatedAt(propagated).build();

        when(currentUserProvider.currentUserId()).thenReturn(ATHLETE_ID);
        when(assignmentRepository.findByAthlete_Id(ATHLETE_ID)).thenReturn(List.of(assignment));

        AssignmentResponse response = assignmentService.listForAthlete().get(0);

        assertTrue(response.hasPendingChanges());
        assertEquals(propagated, response.lastPropagatedAt());
    }

    @Test
    void propagate_liveAssignment_delegatesToPropagator() {
        Block source = Block.builder().id(100L).name("Peaking").owner(coach()).build();
        Block assigned = Block.builder().id(200L).name("Peaking").owner(athlete()).build();
        BlockAssignment assignment = BlockAssignment.builder()
                .id(50L).sourceBlock(source).assignedBlock(assigned)
                .athlete(athlete()).assignedBy(coach()).status(AssignmentStatus.ACTIVE).build();

        when(currentUserProvider.currentUserId()).thenReturn(COACH_ID);
        when(assignmentRepository.findByIdAndAssignedBy_Id(50L, COACH_ID)).thenReturn(Optional.of(assignment));
        when(assignmentRepository.save(assignment)).thenAnswer(inv -> inv.getArgument(0));

        AssignmentResponse response = assignmentService.propagate(50L, PropagationMode.FULL);

        verify(blockPropagator).propagate(source, assigned, ATHLETE_ID, PropagationMode.FULL);
        assertEquals(50L, response.id());
    }

    @Test
    void propagate_cancelledAssignment_throwsBadRequest() {
        Block source = Block.builder().id(100L).owner(coach()).build();
        Block assigned = Block.builder().id(200L).owner(athlete()).build();
        BlockAssignment assignment = BlockAssignment.builder()
                .id(50L).sourceBlock(source).assignedBlock(assigned)
                .athlete(athlete()).assignedBy(coach()).status(AssignmentStatus.CANCELLED).build();

        when(currentUserProvider.currentUserId()).thenReturn(COACH_ID);
        when(assignmentRepository.findByIdAndAssignedBy_Id(50L, COACH_ID)).thenReturn(Optional.of(assignment));

        assertThrows(BadRequestException.class, () -> assignmentService.propagate(50L, PropagationMode.FULL));
        verify(blockPropagator, never()).propagate(any(), any(), anyLong(), any());
    }

    @Test
    void propagateFromBlock_appliesToLiveAssignmentsOfThatBlockOnly() {
        Block source = Block.builder().id(100L).name("Peaking").owner(coach()).build();
        Block copyA = Block.builder().id(200L).owner(athlete()).build();
        Block copyCancelled = Block.builder().id(201L).owner(athlete()).build();
        Block otherSource = Block.builder().id(999L).owner(coach()).build();
        Block copyOther = Block.builder().id(202L).owner(athlete()).build();

        BlockAssignment live = BlockAssignment.builder()
                .id(1L).sourceBlock(source).assignedBlock(copyA)
                .athlete(athlete()).assignedBy(coach()).status(AssignmentStatus.ACTIVE).build();
        BlockAssignment cancelled = BlockAssignment.builder()
                .id(2L).sourceBlock(source).assignedBlock(copyCancelled)
                .athlete(athlete()).assignedBy(coach()).status(AssignmentStatus.CANCELLED).build();
        BlockAssignment otherBlock = BlockAssignment.builder()
                .id(3L).sourceBlock(otherSource).assignedBlock(copyOther)
                .athlete(athlete()).assignedBy(coach()).status(AssignmentStatus.ACTIVE).build();

        when(currentUserProvider.currentUserId()).thenReturn(COACH_ID);
        when(blockRepository.findByIdAndOwner_Id(100L, COACH_ID)).thenReturn(Optional.of(source));
        when(assignmentRepository.findByAssignedBy_Id(COACH_ID))
                .thenReturn(List.of(live, cancelled, otherBlock));

        List<AssignmentResponse> result = assignmentService.propagateFromBlock(100L, PropagationMode.FUTURE_ONLY);

        // Solo la asignacion viva de ESE bloque maestro.
        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).id());
        verify(blockPropagator).propagate(source, copyA, ATHLETE_ID, PropagationMode.FUTURE_ONLY);
        verify(blockPropagator, times(1)).propagate(any(), any(), anyLong(), any());
    }
}
