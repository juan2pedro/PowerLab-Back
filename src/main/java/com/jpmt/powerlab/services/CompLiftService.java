package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.domain.MainPattern;
import com.jpmt.powerlab.models.dto.complift.CompLiftRequest;
import com.jpmt.powerlab.models.dto.complift.CompLiftResponse;

import java.util.List;

public interface CompLiftService {

    List<CompLiftResponse> getAll(Long athleteId);

    CompLiftResponse set(Long athleteId, MainPattern pattern, CompLiftRequest request);

    void delete(Long athleteId, MainPattern pattern);
}
