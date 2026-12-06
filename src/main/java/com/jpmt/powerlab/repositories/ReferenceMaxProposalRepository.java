package com.jpmt.powerlab.repositories;

import com.jpmt.powerlab.models.domain.ProposalStatus;
import com.jpmt.powerlab.models.domain.ReferenceMaxProposal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReferenceMaxProposalRepository extends JpaRepository<ReferenceMaxProposal, Long> {

    /** La propuesta pendiente de un ejercicio (invariante: una como mucho). */
    Optional<ReferenceMaxProposal> findByUser_IdAndExercise_IdAndStatus(Long userId, Long exerciseId, ProposalStatus status);

    /** Bandeja: propuestas del atleta en un estado, más reciente primero. */
    List<ReferenceMaxProposal> findByUser_IdAndStatusOrderByDetectedOnDescIdDesc(Long userId, ProposalStatus status);

    /** Resolución escopada por atleta. */
    Optional<ReferenceMaxProposal> findByIdAndUser_Id(Long id, Long userId);
}
