package com.jpmt.powerlab.services;

import com.jpmt.powerlab.exceptions.BadRequestException;
import com.jpmt.powerlab.exceptions.ConflictException;
import com.jpmt.powerlab.exceptions.ResourceNotFoundException;
import com.jpmt.powerlab.models.domain.Block;
import com.jpmt.powerlab.models.domain.Exercise;
import com.jpmt.powerlab.models.domain.TrainingSessionTemplate;
import com.jpmt.powerlab.models.domain.TrainingSetTemplate;
import com.jpmt.powerlab.models.dto.block.CopyWeekRequest;
import com.jpmt.powerlab.models.dto.trainingsessiontemplate.SetOrderRequest;
import com.jpmt.powerlab.models.dto.trainingsessiontemplate.TrainingSessionTemplateDetailResponse;
import com.jpmt.powerlab.models.dto.trainingsessiontemplate.TrainingSessionTemplateRequest;
import com.jpmt.powerlab.models.dto.trainingsessiontemplate.TrainingSessionTemplateSummaryResponse;
import com.jpmt.powerlab.models.dto.trainingsettemplate.TrainingSetTemplateRequest;
import com.jpmt.powerlab.models.dto.trainingsettemplate.TrainingSetTemplateResponse;
import com.jpmt.powerlab.models.dto.trainingsettemplate.TrainingSetTemplateUpdateRequest;
import com.jpmt.powerlab.models.mappers.TrainingSessionTemplateMapper;
import com.jpmt.powerlab.models.mappers.TrainingSetTemplateMapper;
import com.jpmt.powerlab.repositories.BlockRepository;
import com.jpmt.powerlab.repositories.ExerciseRepository;
import com.jpmt.powerlab.repositories.TrainingSessionTemplateRepository;
import com.jpmt.powerlab.repositories.TrainingSetTemplateRepository;
import com.jpmt.powerlab.security.CurrentUserProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toSet;

@Service
public class TrainingSessionServiceImpl implements TrainingSessionService {

    private static final String TSESSIONT = "TrainingSessionTemplate";

    private final TrainingSessionTemplateRepository sessionRepository;
    private final TrainingSetTemplateRepository setRepository;
    private final ExerciseRepository exerciseRepository;
    private final TrainingSessionTemplateMapper sessionMapper;
    private final TrainingSetTemplateMapper setMapper;
    private final PrescribedWeightResolver prescribedWeightResolver;
    private final BlockRepository blockRepository;
    private final CurrentUserProvider currentUserProvider;
    private final BlockEditGuard blockEditGuard;
    private final BlockCopier blockCopier;

    public TrainingSessionServiceImpl(TrainingSessionTemplateRepository sessionRepository, TrainingSetTemplateRepository setRepository, ExerciseRepository exerciseRepository, TrainingSessionTemplateMapper sessionMapper, TrainingSetTemplateMapper setMapper, PrescribedWeightResolver prescribedWeightResolver, BlockRepository blockRepository, CurrentUserProvider currentUserProvider, BlockEditGuard blockEditGuard, BlockCopier blockCopier) {
        this.sessionRepository = sessionRepository;
        this.setRepository = setRepository;
        this.exerciseRepository = exerciseRepository;
        this.sessionMapper = sessionMapper;
        this.setMapper = setMapper;
        this.prescribedWeightResolver = prescribedWeightResolver;
        this.blockRepository = blockRepository;
        this.currentUserProvider = currentUserProvider;
        this.blockEditGuard = blockEditGuard;
        this.blockCopier = blockCopier;
    }

    /** El dueno de una plantilla se deriva de su bloque: template.block.owner. */
    private void assertSetOwned(TrainingSetTemplate set) {
        Long ownerId = currentUserProvider.currentUserId();
        if (!set.getSessionTemplate().getBlock().getOwner().getId().equals(ownerId)) {
            throw new ResourceNotFoundException("TrainingSetTemplate", "id", set.getId());
        }
    }

    @Transactional(readOnly = true)
    @Override
    public List<TrainingSessionTemplateSummaryResponse> findAllSession() {
        List<TrainingSessionTemplate> entities = sessionRepository.findAllByOwnerId(currentUserProvider.currentUserId());
        return entities.stream().map(sessionMapper::toSummaryResponse).toList();
    }


    @Transactional(readOnly = true)
    @Override
    public List<TrainingSessionTemplateSummaryResponse> findAllSessionByBlockIdAndWeekNumber(Long blockId, Integer weekNumber) {
        List<TrainingSessionTemplate> entities = sessionRepository.findByBlock_IdAndWeekNumberAndBlock_Owner_IdOrderByDayIndexAsc(
                blockId, weekNumber, currentUserProvider.currentUserId());
        return entities.stream().map(sessionMapper::toSummaryResponse).toList();
    }

    @Transactional
    @Override
    public TrainingSessionTemplateDetailResponse saveSession(TrainingSessionTemplateRequest request) {

        Block block = blockRepository.findByIdAndOwner_Id(request.blockId(), currentUserProvider.currentUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Block", "id", request.blockId()));
        blockEditGuard.assertEditableAndTouch(block);
        TrainingSessionTemplate entity = sessionMapper.toEntity(request);
        entity.setBlock(block);
        TrainingSessionTemplate saved = sessionRepository.save(entity);
        return sessionMapper.toDetailResponse(saved,Map.of());
    }

    @Override
    @Transactional
    public TrainingSessionTemplateDetailResponse updateSession(Long id, TrainingSessionTemplateRequest request) {
        Long ownerId = currentUserProvider.currentUserId();
        Block block = blockRepository.findByIdAndOwner_Id(request.blockId(), ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Block", "id", request.blockId()));
        blockEditGuard.assertEditableAndTouch(block);
        TrainingSessionTemplate entity = sessionRepository.findByIdAndOwnerOrderByDisplayOrder(id, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException(TSESSIONT, "id", id));
        entity.setBlock(block);
        sessionMapper.updateEntityFromRequest(request, entity);
        TrainingSessionTemplate saved = sessionRepository.save(entity);
        return sessionMapper.toDetailResponse(saved, Map.of());
    }

    @Transactional
    @Override
    public void deleteSessionById(Long id) {
        TrainingSessionTemplate entity = sessionRepository.findByIdAndOwnerOrderByDisplayOrder(id, currentUserProvider.currentUserId())
                .orElseThrow(() -> new ResourceNotFoundException(TSESSIONT, "id", id));
        blockEditGuard.assertEditableAndTouch(entity.getBlock());
        sessionRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    @Override
    public TrainingSessionTemplateDetailResponse findSessionById(Long id) {
        Long ownerId = currentUserProvider.currentUserId();
        TrainingSessionTemplate entity = sessionRepository.findByIdAndOwnerOrderByDisplayOrder(id, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException(TSESSIONT, "id", id));

        return sessionMapper.toDetailResponse(entity, prescribedWeightResolver.resolveAll(entity.getTrainingSets(), ownerId));
    }

    @Transactional
    @Override
    public TrainingSetTemplateResponse saveSet(Long sessionId, TrainingSetTemplateRequest request) {
        if (!request.amrap() && request.targetRepsMin() == null) {
            throw new BadRequestException("targetRepsMin required when amrap=false");
        }
        if (request.targetRepsMin() != null && request.targetRepsMax() != null
                && request.targetRepsMin() > request.targetRepsMax()) {
            throw new BadRequestException("targetRepsMin cannot be greater than targetRepsMax");
        }
        TrainingSessionTemplate session = sessionRepository.findByIdAndOwnerOrderByDisplayOrder(sessionId, currentUserProvider.currentUserId())
                .orElseThrow(() -> new ResourceNotFoundException(TSESSIONT, "id", sessionId));
        blockEditGuard.assertEditableAndTouch(session.getBlock());

            Exercise exercise = exerciseRepository.findById(request.exerciseId())
                    .orElseThrow(() -> new ResourceNotFoundException("Exercise", "id", request.exerciseId()));

            TrainingSetTemplate setTemplate = setMapper.toEntity(request);
            setTemplate.setSessionTemplate(session);
            setTemplate.setExercise(exercise);
            setTemplate.setReferenceExercise(resolveReferenceExercise(request.referenceExerciseId()));

            TrainingSetTemplate saved = setRepository.save(setTemplate);
            return setMapper.toResponse(saved);
        }

    private Exercise resolveReferenceExercise(Long referenceExerciseId) {
        if (referenceExerciseId == null) {
            return null;
        }
        return exerciseRepository.findById(referenceExerciseId)
                .orElseThrow(() -> new ResourceNotFoundException("Exercise", "id", referenceExerciseId));
    }

    @Override
    @Transactional
    public TrainingSetTemplateResponse updateSet(Long id, TrainingSetTemplateUpdateRequest request) {
        TrainingSetTemplate entity = setRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("TrainingSetTemplate", "id", id));
        assertSetOwned(entity);
        blockEditGuard.assertEditableAndTouch(entity.getSessionTemplate().getBlock());

        setMapper.updateEntityFromRequest(request, entity);

        if (request.exerciseId() != null) {
            Exercise exercise = exerciseRepository.findById(request.exerciseId())
                    .orElseThrow(() -> new ResourceNotFoundException("Exercise", "id", request.exerciseId()));
            entity.setExercise(exercise);
        }
        if (request.referenceExerciseId() != null) {
            entity.setReferenceExercise(resolveReferenceExercise(request.referenceExerciseId()));
        }

        TrainingSetTemplate saved = setRepository.save(entity);
        return setMapper.toResponse(saved);
    }

    @Transactional
    @Override
    public void deleteSetById(Long id) {
        TrainingSetTemplate entity = setRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("TrainingSetTemplate", "id", id));
        assertSetOwned(entity);
        blockEditGuard.assertEditableAndTouch(entity.getSessionTemplate().getBlock());
        setRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    @Override
    public TrainingSetTemplateResponse findSetById(Long id) {
        TrainingSetTemplate entity = setRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("TrainingSetTemplate", "id", id));
        assertSetOwned(entity);
        return setMapper.toResponse(entity);
    }

    @Transactional(readOnly = true)
    @Override
    public List<TrainingSetTemplateResponse> findBySessionIdWithExercise(Long sessionId) {
        TrainingSessionTemplate session = sessionRepository.findByIdAndOwnerOrderByDisplayOrder(sessionId, currentUserProvider.currentUserId())
                .orElseThrow(() -> new ResourceNotFoundException(TSESSIONT, "id", sessionId));

        return session.getTrainingSets().stream()
                .map(setMapper::toResponse)
                .toList();
    }

    @Transactional
    @Override
    public void reorderSets(Long sessionId, List<SetOrderRequest> order) {
        TrainingSessionTemplate session = sessionRepository.findByIdAndOwnerOrderByDisplayOrder(sessionId, currentUserProvider.currentUserId())
                .orElseThrow(() -> new ResourceNotFoundException(TSESSIONT, "id", sessionId));
        blockEditGuard.assertEditableAndTouch(session.getBlock());
        Map<Long, Integer> byId = order.stream()
                .collect(toMap(SetOrderRequest::id, SetOrderRequest::displayOrder));

        List<TrainingSetTemplate> sets = setRepository.findBySessionTemplateId(sessionId);

        if (!sets.stream().map(TrainingSetTemplate::getId).collect(toSet()).containsAll(byId.keySet())) {
            throw new BadRequestException("Algun set no pertenece a la sesion " + sessionId);
        }

        sets.forEach(s -> {
            Integer newOrder = byId.get(s.getId());
            if (newOrder != null) s.setDisplayOrder(newOrder);
        });
    }

    @Transactional
    @Override
    public List<TrainingSessionTemplateSummaryResponse> copyWeek(Long blockId, Integer sourceWeek, CopyWeekRequest request) {
        Block block = blockRepository.findByIdAndOwner_Id(blockId, currentUserProvider.currentUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Block", "id", blockId));
        blockEditGuard.assertEditable(block);

        Integer targetWeek = request.targetWeek();
        if (targetWeek == null || targetWeek < 1) {
            throw new BadRequestException("targetWeek debe ser >= 1");
        }

        List<TrainingSessionTemplate> sourceDays =
                sessionRepository.findByBlock_IdAndWeekNumberOrderByDayIndexAsc(blockId, sourceWeek);
        if (sourceDays.isEmpty()) {
            throw new BadRequestException("La semana " + sourceWeek + " no tiene sesiones que copiar");
        }

        List<TrainingSessionTemplate> targetDays =
                sessionRepository.findByBlock_IdAndWeekNumberOrderByDayIndexAsc(blockId, targetWeek);
        if (!targetDays.isEmpty()) {
            if (!request.replace()) {
                throw new ConflictException("La semana " + targetWeek
                        + " ya tiene sesiones; usa replace=true para sustituirla");
            }
            deleteDays(targetDays);
        }

        List<TrainingSessionTemplate> created = new ArrayList<>();
        for (TrainingSessionTemplate sourceDay : sourceDays) {
            TrainingSessionTemplate newDay = sessionRepository.save(blockCopier.newDay(sourceDay, block, targetWeek));
            List<TrainingSetTemplate> copiedSets = setRepository.findBySessionTemplateId(sourceDay.getId()).stream()
                    .map(sourceSet -> blockCopier.newSet(sourceSet, newDay))
                    .toList();
            setRepository.saveAll(copiedSets);
            created.add(newDay);
        }
        block.touchContent();
        return created.stream().map(sessionMapper::toSummaryResponse).toList();
    }

    @Transactional
    @Override
    public void clearWeek(Long blockId, Integer week) {
        Block block = blockRepository.findByIdAndOwner_Id(blockId, currentUserProvider.currentUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Block", "id", blockId));
        blockEditGuard.assertEditable(block);

        List<TrainingSessionTemplate> days =
                sessionRepository.findByBlock_IdAndWeekNumberOrderByDayIndexAsc(blockId, week);
        if (days.isEmpty()) {
            return;
        }
        deleteDays(days);
        block.touchContent();
    }

    /** Borra dias y sus sets (sets primero: la copia puede tener filas sin la coleccion cargada). */
    private void deleteDays(List<TrainingSessionTemplate> days) {
        for (TrainingSessionTemplate day : days) {
            setRepository.deleteAll(setRepository.findBySessionTemplateId(day.getId()));
        }
        sessionRepository.deleteAll(days);
        sessionRepository.flush();
    }
}

