package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.domain.*;
import com.jpmt.powerlab.repositories.BlockRepository;
import com.jpmt.powerlab.repositories.TrainingSessionTemplateRepository;
import com.jpmt.powerlab.repositories.TrainingSetTemplateRepository;
import com.jpmt.powerlab.repositories.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Reproduce el flujo real: el coach edita su bloque maestro y propaga a la copia del atleta.
 * Verifica contra H2 (no mocks) QUE bloque se modifica.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional // rollback al terminar: no contamina la H2 compartida por otros tests
class BlockPropagationIntegrationTest {

    @Autowired private BlockCopier blockCopier;
    @Autowired private BlockPropagator blockPropagator;
    @Autowired private UserRepository userRepository;
    @Autowired private BlockRepository blockRepository;
    @Autowired private TrainingSessionTemplateRepository dayRepository;
    @Autowired private TrainingSetTemplateRepository setRepository;

    @Test
    void propagate_updatesAthleteCopyFromMaster_withoutErasingMasterEdits() {
        User coach = userRepository.save(User.builder()
                .email("coach@test.com").username("coach").passwordHash("x").coach(true).build());
        User athlete = userRepository.save(User.builder()
                .email("athlete@test.com").username("athlete").passwordHash("x").build());

        // Master del coach: 1 dia, 1 set (100 kg).
        Block master = blockRepository.save(Block.builder().name("Master").owner(coach).build());
        TrainingSessionTemplate masterDay = dayRepository.save(TrainingSessionTemplate.builder()
                .block(master).weekNumber(1).dayIndex(1).conjugatedDayType(ConjugatedDayType.NONE).build());
        setRepository.save(TrainingSetTemplate.builder()
                .sessionTemplate(masterDay).displayOrder(1).targetSets(5).targetWeight(100.0).build());

        // Asignar (copia profunda al atleta).
        Block copy = blockCopier.deepCopy(master, athlete);

        // El COACH edita el master: sube el peso a 140 y anade un segundo set (los "cambios nuevos").
        TrainingSetTemplate masterSet = setRepository.findBySessionTemplateId(masterDay.getId()).get(0);
        masterSet.setTargetWeight(140.0);
        setRepository.save(masterSet);
        setRepository.save(TrainingSetTemplate.builder()
                .sessionTemplate(masterDay).displayOrder(2).targetSets(3).targetWeight(120.0).build());

        // Propagar master -> copia.
        blockPropagator.propagate(master, copy, athlete.getId(), PropagationMode.FULL);

        // El master CONSERVA sus cambios (2 sets, incluye 140).
        List<TrainingSetTemplate> masterSets = setRepository.findBySessionTemplateId(masterDay.getId());
        assertEquals(2, masterSets.size(), "El master no debe perder sets al propagar");
        assertTrue(masterSets.stream().anyMatch(s -> s.getTargetWeight() == 140.0),
                "El master debe conservar la edicion (140 kg)");

        // La COPIA del atleta refleja ahora el master (2 sets, incluye 140).
        Long copyDayId = dayRepository.findByBlock_IdOrderByWeekNumberAscDayIndexAsc(copy.getId()).get(0).getId();
        List<TrainingSetTemplate> copySets = setRepository.findBySessionTemplateId(copyDayId);
        assertEquals(2, copySets.size(), "La copia debe recibir los sets del master");
        assertTrue(copySets.stream().anyMatch(s -> s.getTargetWeight() == 140.0),
                "La copia debe recibir la edicion (140 kg)");
    }
}
