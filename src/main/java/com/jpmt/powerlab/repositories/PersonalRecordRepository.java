package com.jpmt.powerlab.repositories;

import com.jpmt.powerlab.models.domain.PersonalRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PersonalRecordRepository extends JpaRepository<PersonalRecord, Long> {

    /** Mejor marca real vigente del ejercicio (la de mayor peso). */
    Optional<PersonalRecord> findTopByUser_IdAndExercise_IdOrderByWeightDesc(Long userId, Long exerciseId);

    /** Histórico de un ejercicio, más reciente primero. */
    List<PersonalRecord> findByUser_IdAndExercise_IdOrderByDateDescIdDesc(Long userId, Long exerciseId);

    /** Histórico completo del atleta, más reciente primero. */
    List<PersonalRecord> findByUser_IdOrderByDateDescIdDesc(Long userId);
}
