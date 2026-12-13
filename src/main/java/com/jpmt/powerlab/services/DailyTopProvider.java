package com.jpmt.powerlab.services;

import com.jpmt.powerlab.models.domain.SlotCode;
import com.jpmt.powerlab.models.domain.WorkoutSession;

import java.util.Optional;

/**
 * Resuelve el "top del día": el peso más pesado que el atleta ha ejecutado hoy en un slot
 * concreto. Es la base de los backdowns pautados como porcentaje del tope (p.ej. "subir a un
 * tope en SQ1 y hacer el volumen al 85% de ese tope").
 * <p>
 * A diferencia del 1RM de referencia, solo existe durante la ejecución y cambia a medida que el
 * atleta registra series; por eso la fuente son los {@code WorkoutSet} ya ejecutados de la sesión,
 * no la biblioteca de plantillas.
 */
public interface DailyTopProvider {

    /**
     * @param session           sesión del día con sus entries y series ejecutadas ya cargadas.
     * @param referenceSlotCode slot cuyo tope se toma como base (vía {@code WorkoutEntry.sourceTemplate.slotCode}).
     * @return el peso máximo ejecutado en ese slot, o vacío si aún no se ha ejecutado nada o no
     * hay slot de referencia.
     */
    Optional<Double> topKg(WorkoutSession session, SlotCode referenceSlotCode);

    /**
     * Fallback cuando no se puede localizar el tope por slot: el máximo ejecutado hoy del propio
     * ejercicio pautado, mirando los {@code WorkoutEntry} por {@code exercise}.
     *
     * @return el peso máximo ejecutado hoy de ese ejercicio, o vacío si no se ha ejecutado o no hay ejercicio.
     */
    Optional<Double> topKgByExercise(WorkoutSession session, Long exerciseId);
}
