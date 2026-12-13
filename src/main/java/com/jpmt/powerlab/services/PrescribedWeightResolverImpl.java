package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.domain.*;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class PrescribedWeightResolverImpl implements PrescribedWeightResolver {

    private final OneRepMaxProvider oneRepMaxProvider;
    private final CompLiftProvider compLiftProvider;
    private final DailyTopProvider dailyTopProvider;

    public PrescribedWeightResolverImpl(OneRepMaxProvider oneRepMaxProvider,
                                        CompLiftProvider compLiftProvider,
                                        DailyTopProvider dailyTopProvider) {
        this.oneRepMaxProvider = oneRepMaxProvider;
        this.compLiftProvider = compLiftProvider;
        this.dailyTopProvider = dailyTopProvider;
    }

    @Override
    public Map<Long, ResolvedPrescription> resolveAll(Collection<TrainingSetTemplate> sets, Long athleteId, LocalDate asOf,
                                                      WorkoutSession executionContext) {
        Map<Long, ResolvedPrescription> result = new HashMap<>();
        for (TrainingSetTemplate set : sets) {
            if (set.getId() == null) {
                continue;
            }
            Optional<Double> base = referenceBase(set, athleteId, asOf, executionContext);
            ResolvedPrescription resolved = new ResolvedPrescription(
                    resolveWeight(set, base),
                    resolveBand(set.getTargetResistanceMinPct(), base),
                    resolveBand(set.getTargetResistanceMaxPct(), base));
            if (!resolved.isEmpty()) {
                result.put(set.getId(), resolved);
            }
        }
        return result;
    }

    /** Tipos de intensidad porcentual cuya base sabemos resolver hoy. {@code PERCENTAGE_ERM} aún no. */
    private boolean resolvesBarWeight(IntensityType type) {
        return type == IntensityType.PERCENTAGE_1RM || type == IntensityType.PERCENTAGE_DIALY_TOP;
    }

    /** Peso de barra desde la intensidad porcentual. No se resuelve si hay peso fijo explícito. */
    private Double resolveWeight(TrainingSetTemplate set, Optional<Double> base) {
        if (set.getTargetWeight() != null || !resolvesBarWeight(set.getTargetIntensityType())) {
            return null;
        }
        return base.map(b -> applyPct(b, set.getTargetIntensityMin())).orElse(null);
    }

    /** Resistencia de banda: mismo origen (RM de referencia), otro porcentaje. Firmado = reverse. */
    private Double resolveBand(Integer pct, Optional<Double> base) {
        if (pct == null) {
            return null;
        }
        return base.map(b -> applyPct(b, pct.doubleValue())).orElse(null);
    }

    /** Cuenta pura compartida por barra y bandas. */
    private Double applyPct(double base, Double pct) {
        return pct == null ? null : base * pct / 100.0;
    }

    /**
     * Valor base en kg sobre el que se aplican los porcentajes, según el {@link IntensityType} del set.
     * {@code PERCENTAGE_DIALY_TOP} toma el tope ya ejecutado hoy (solo resoluble en ejecución); el resto
     * ({@code PERCENTAGE_1RM} y las bandas de cualquier tipo) toma el 1RM de referencia del atleta.
     */
    private Optional<Double> referenceBase(TrainingSetTemplate set, Long athleteId, LocalDate asOf, WorkoutSession ctx) {
        if (set.getTargetIntensityType() == IntensityType.PERCENTAGE_DIALY_TOP) {
            return dailyTopBase(set, ctx);
        }
        return referenceExerciseId(set, athleteId)
                .flatMap(exerciseId -> oneRepMaxProvider.referenceMax(athleteId, exerciseId, asOf));
    }

    /**
     * Tope del día: primero por slot ({@code referenceSlotCode} o, si no, el {@code slotCode} del propio
     * set); si ese slot aún no tiene nada ejecutado, cae al tope del propio ejercicio pautado.
     */
    private Optional<Double> dailyTopBase(TrainingSetTemplate set, WorkoutSession ctx) {
        SlotCode slot = set.getReferenceSlotCode() != null ? set.getReferenceSlotCode() : set.getSlotCode();
        Optional<Double> bySlot = dailyTopProvider.topKg(ctx, slot);
        if (bySlot.isPresent()) {
            return bySlot;
        }
        Long exerciseId = set.getExercise() != null ? set.getExercise().getId() : null;
        return dailyTopProvider.topKgByExercise(ctx, exerciseId);
    }

    /**
     * El ejercicio cuyo 1RM es la referencia, según el {@link ReferenceSource} del set:
     * {@code SELF} = el propio ejercicio pautado; {@code COMPETITION} (por defecto) = el comp-lift
     * del atleta para el {@code mainPattern} del ejercicio (sumo o convencional en el peso muerto).
     */
    private Optional<Long> referenceExerciseId(TrainingSetTemplate set, Long athleteId) {
        if (set.getExercise() == null) {
            return Optional.empty();
        }
        if (set.getReferenceSource() == ReferenceSource.SELF) {
            return Optional.ofNullable(set.getExercise().getId());
        }
        MainPattern lift = set.getExercise().getMainPattern();
        if (lift == null) {
            return Optional.empty();
        }
        return compLiftProvider.compLiftExerciseId(athleteId, lift);
    }
}
