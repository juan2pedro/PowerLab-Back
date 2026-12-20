package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.domain.*;
import com.jpmt.powerlab.models.dto.workoutset.WorkoutSetRequest;
import com.jpmt.powerlab.repositories.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Una serie puede ser el origen de un PR automático y de una propuesta de RM. Verifica contra H2
 * (no mocks) que esas referencias no impiden borrarla y que el récord se recalcula.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional // rollback al terminar: no contamina la H2 compartida por otros tests
class WorkoutSetDeletionIntegrationTest {

    @Autowired private WorkoutService workoutService;
    @Autowired private UserRepository userRepository;
    @Autowired private ExerciseRepository exerciseRepository;
    @Autowired private WorkoutSessionRepository sessionRepository;
    @Autowired private WorkoutEntryRepository entryRepository;
    @Autowired private WorkoutSetRepository setRepository;
    @Autowired private PersonalRecordRepository personalRecordRepository;
    @Autowired private ReferenceMaxRepository referenceMaxRepository;
    @Autowired private ReferenceMaxProposalRepository proposalRepository;
    @Autowired private EntityManager entityManager;

    private User athlete;
    private Exercise squat;
    private WorkoutSession session;
    private WorkoutEntry entry;

    @BeforeEach
    void setUp() {
        athlete = userRepository.save(User.builder()
                .email("delete-set@test.com").username("delete-set").passwordHash("x").build());
        squat = exerciseRepository.save(Exercise.builder()
                .baseName("Squat").mainPattern(MainPattern.SQUAT).unilateral(false).build());
        session = sessionRepository.save(WorkoutSession.builder()
                .date(LocalDate.now()).owner(athlete).status(Status.IN_PROGRESS).build());
        entry = entryRepository.save(WorkoutEntry.builder()
                .session(session).exercise(squat).displayOrder(1).build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(String.valueOf(athlete.getId()), null, List.of()));
        flushAndClear();
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void deletingTheRecordSet_removesItsRecordAndProposal_andKeepsTheReferenceMax() {
        saveReferenceMax(150.0);
        Long topId = logSet(1, 200.0);
        assertEquals(1, records().size(), "precondicion: la serie es PR");
        assertTrue(pendingProposal(), "precondicion: la serie genera una propuesta de RM");

        workoutService.deleteWorkoutSetById(topId);
        flushAndClear();

        assertFalse(setRepository.existsById(topId));
        assertTrue(records().isEmpty());
        assertFalse(pendingProposal());
        assertEquals(1, referenceMaxRepository
                .findByUser_IdAndExercise_IdOrderByEffectiveFromDescIdDesc(athlete.getId(), squat.getId()).size());
    }

    @Test
    void deletingTheRecordSet_promotesTheNextBestSet() {
        Long topId = logSet(1, 200.0);
        Long backoffId = logSet(2, 170.0);

        workoutService.deleteWorkoutSetById(topId);
        flushAndClear();

        List<PersonalRecord> records = records();
        assertEquals(1, records.size());
        assertEquals(backoffId, records.get(0).getSourceSet().getId());
    }

    @Test
    void deletingASet_keepsDeclaredRecords() {
        Long setId = logSet(1, 200.0);
        personalRecordRepository.save(PersonalRecord.builder()
                .user(athlete).exercise(squat).date(LocalDate.now()).weight(220.0)
                .context(PrContext.DECLARED).build());

        workoutService.deleteWorkoutSetById(setId);
        flushAndClear();

        assertEquals(List.of(PrContext.DECLARED), records().stream().map(PersonalRecord::getContext).toList());
    }

    @Test
    void deletingTheEntry_removesTheRecordsOfItsSets() {
        logSet(1, 200.0);

        workoutService.deleteWorkoutEntryById(entry.getId());
        flushAndClear();

        assertFalse(entryRepository.existsById(entry.getId()));
        assertTrue(records().isEmpty());
    }

    @Test
    void deletingTheWorkout_removesTheRecordsOfItsSets() {
        logSet(1, 200.0);

        workoutService.deleteWorkoutById(session.getId());
        flushAndClear();

        assertFalse(sessionRepository.existsById(session.getId()));
        assertTrue(records().isEmpty());
    }

    private Long logSet(int sequenceNumber, double weight) {
        Long id = workoutService.saveWorkoutSet(entry.getId(), request(sequenceNumber, weight)).id();
        flushAndClear();
        return id;
    }

    private WorkoutSetRequest request(int sequenceNumber, double weight) {
        return new WorkoutSetRequest(sequenceNumber, 1, weight, 10.0, null, null, SetType.WORKING);
    }

    private void saveReferenceMax(double valueKg) {
        referenceMaxRepository.save(ReferenceMax.builder()
                .user(athlete).exercise(squat).valueKg(valueKg).effectiveFrom(LocalDate.now())
                .source(ReferenceMaxSource.MANUAL).createdBy(athlete).build());
        flushAndClear();
    }

    private List<PersonalRecord> records() {
        return personalRecordRepository.findByUser_IdAndExercise_IdOrderByDateDescIdDesc(athlete.getId(), squat.getId());
    }

    private boolean pendingProposal() {
        return proposalRepository.findByUser_IdAndExercise_IdAndStatus(
                athlete.getId(), squat.getId(), ProposalStatus.PENDING).isPresent();
    }

    /** Cada petición real llega con un contexto de persistencia vacío. */
    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
