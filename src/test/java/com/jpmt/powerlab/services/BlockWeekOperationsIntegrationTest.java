package com.jpmt.powerlab.services;

import com.jpmt.powerlab.exceptions.BadRequestException;
import com.jpmt.powerlab.exceptions.ConflictException;
import com.jpmt.powerlab.models.domain.*;
import com.jpmt.powerlab.models.dto.block.CopyWeekRequest;
import com.jpmt.powerlab.repositories.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Operaciones por semana sobre un bloque (Fase 3) contra H2 real: copiar (409/replace), vaciar y el
 * guard de copia asignada. Valida ademas que las migraciones V24/V25 corren en H2.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BlockWeekOperationsIntegrationTest {

    @Autowired private TrainingSessionService trainingSessionService;
    @Autowired private BlockCopier blockCopier;
    @Autowired private UserRepository userRepository;
    @Autowired private BlockRepository blockRepository;
    @Autowired private BlockAssignmentRepository assignmentRepository;
    @Autowired private TrainingSessionTemplateRepository dayRepository;
    @Autowired private TrainingSetTemplateRepository setRepository;
    @Autowired private EntityManager entityManager;

    private User owner;
    private Block block;

    @BeforeEach
    void setUp() {
        owner = userRepository.save(User.builder()
                .email("week-ops@test.com").username("week-ops").passwordHash("x").build());
        block = blockRepository.save(Block.builder().name("Mesociclo").owner(owner).build());
        newDayWithSet(1, 1, 100.0);
        newDayWithSet(1, 2, 120.0);
        authenticateAs(owner);
        flushAndClear();
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void copyWeek_toEmptyWeek_duplicatesDaysAndSets() {
        trainingSessionService.copyWeek(block.getId(), 1, new CopyWeekRequest(2, false));
        flushAndClear();

        List<TrainingSessionTemplate> week2 =
                dayRepository.findByBlock_IdAndWeekNumberOrderByDayIndexAsc(block.getId(), 2);
        assertEquals(2, week2.size());
        assertEquals(2, setRepository.findBySessionTemplateId(week2.get(0).getId()).size()
                + setRepository.findBySessionTemplateId(week2.get(1).getId()).size());
    }

    @Test
    void copyWeek_toOccupiedWeek_withoutReplace_conflict() {
        trainingSessionService.copyWeek(block.getId(), 1, new CopyWeekRequest(2, false));
        flushAndClear();

        assertThrows(ConflictException.class,
                () -> trainingSessionService.copyWeek(block.getId(), 1, new CopyWeekRequest(2, false)));
    }

    @Test
    void copyWeek_toOccupiedWeek_withReplace_substitutes() {
        trainingSessionService.copyWeek(block.getId(), 1, new CopyWeekRequest(2, false));
        flushAndClear();
        // Anadimos un tercer dia a la semana 1 y re-copiamos con replace.
        newDayWithSet(1, 3, 140.0);
        flushAndClear();

        trainingSessionService.copyWeek(block.getId(), 1, new CopyWeekRequest(2, true));
        flushAndClear();

        assertEquals(3, dayRepository.findByBlock_IdAndWeekNumberOrderByDayIndexAsc(block.getId(), 2).size());
    }

    @Test
    void copyWeek_emptySourceWeek_badRequest() {
        assertThrows(BadRequestException.class,
                () -> trainingSessionService.copyWeek(block.getId(), 9, new CopyWeekRequest(2, false)));
    }

    @Test
    void clearWeek_removesDaysAndSets() {
        trainingSessionService.clearWeek(block.getId(), 1);
        flushAndClear();

        assertTrue(dayRepository.findByBlock_IdAndWeekNumberOrderByDayIndexAsc(block.getId(), 1).isEmpty());
    }

    @Test
    void copyWeek_onAssignedCopy_forbidden() {
        // Convertimos el bloque en copia asignada creando una asignacion que lo apunte como assigned_block.
        User coach = userRepository.save(User.builder()
                .email("coach-week@test.com").username("coach-week").passwordHash("x").coach(true).build());
        Block source = blockRepository.save(Block.builder().name("Master").owner(coach).build());
        assignmentRepository.save(BlockAssignment.builder()
                .sourceBlock(source).assignedBlock(block).athlete(owner).assignedBy(coach)
                .startWeek(1).status(AssignmentStatus.ACTIVE).build());
        flushAndClear();

        assertThrows(AccessDeniedException.class,
                () -> trainingSessionService.copyWeek(block.getId(), 1, new CopyWeekRequest(2, false)));
    }

    private void newDayWithSet(int week, int dayIndex, double weight) {
        TrainingSessionTemplate day = dayRepository.save(TrainingSessionTemplate.builder()
                .block(block).weekNumber(week).dayIndex(dayIndex).conjugatedDayType(ConjugatedDayType.NONE).build());
        setRepository.save(TrainingSetTemplate.builder()
                .sessionTemplate(day).displayOrder(1).targetSets(5).targetWeight(weight).build());
    }

    private void authenticateAs(User user) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(String.valueOf(user.getId()), null, List.of()));
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
