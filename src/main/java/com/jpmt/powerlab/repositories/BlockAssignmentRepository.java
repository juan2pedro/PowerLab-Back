package com.jpmt.powerlab.repositories;

import com.jpmt.powerlab.models.domain.AssignmentStatus;
import com.jpmt.powerlab.models.domain.BlockAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BlockAssignmentRepository extends JpaRepository<BlockAssignment, Long> {

    List<BlockAssignment> findByAssignedBy_Id(Long coachId);

    List<BlockAssignment> findByAssignedBy_IdAndAthlete_Id(Long coachId, Long athleteId);

    List<BlockAssignment> findByAssignedBy_IdAndStatus(Long coachId, AssignmentStatus status);

    List<BlockAssignment> findByAthlete_Id(Long athleteId);

    Optional<BlockAssignment> findByAthlete_IdAndStatus(Long athleteId, AssignmentStatus status);

    boolean existsByAthlete_IdAndStatusIn(Long athleteId, List<AssignmentStatus> statuses);

    Optional<BlockAssignment> findByIdAndAssignedBy_Id(Long id, Long coachId);

    Optional<BlockAssignment> findByIdAndAthlete_Id(Long id, Long athleteId);
}
