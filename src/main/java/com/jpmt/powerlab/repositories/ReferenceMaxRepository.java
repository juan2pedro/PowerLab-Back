package com.jpmt.powerlab.repositories;

import com.jpmt.powerlab.models.domain.ReferenceMax;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ReferenceMaxRepository extends JpaRepository<ReferenceMax, Long> {

    /**
     * RM vigente de un ejercicio a una fecha: la fila con mayor {@code effectiveFrom <= asOf}
     * (carry-forward). Empate de fecha → gana la de id mayor (la fijada después).
     */
    Optional<ReferenceMax> findTopByUser_IdAndExercise_IdAndEffectiveFromLessThanEqualOrderByEffectiveFromDescIdDesc(
            Long userId, Long exerciseId, LocalDate asOf);

    /** Histórico de un ejercicio, más reciente primero. */
    List<ReferenceMax> findByUser_IdAndExercise_IdOrderByEffectiveFromDescIdDesc(Long userId, Long exerciseId);

    /** Todo el histórico del atleta (para resolver los vigentes por ejercicio en memoria). */
    List<ReferenceMax> findByUser_IdOrderByExercise_IdAscEffectiveFromDescIdDesc(Long userId);
}