package com.jpmt.powerlab.repositories;

import com.jpmt.powerlab.models.domain.MainPattern;
import com.jpmt.powerlab.models.domain.UserCompLift;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserCompLiftRepository extends JpaRepository<UserCompLift, Long> {

    Optional<UserCompLift> findByUser_IdAndPattern(Long userId, MainPattern pattern);

    List<UserCompLift> findByUser_Id(Long userId);
}
