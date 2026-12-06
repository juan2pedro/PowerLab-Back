package com.jpmt.powerlab.services;

public interface AuthorizationService {

    /**
     * Resuelve el atleta cuyos datos se van a leer.
     * - Si {@code requestedAthleteId} es null o es el propio usuario -> el usuario actual.
     * - Si es otro usuario -> solo si el actual es su coach ACTIVO; si no, 403.
     */
    Long resolveReadableAthlete(Long requestedAthleteId);

    /**
     * Resuelve el atleta sobre cuyos datos se va a <strong>escribir</strong> (p.ej. fijar su RM de
     * referencia o resolver una propuesta).
     * - Si {@code requestedAthleteId} es null o es el propio usuario -> el usuario actual.
     * - Si es otro usuario -> solo si el actual es su coach ACTIVO; si no, 403.
     */
    Long resolveWritableAthlete(Long requestedAthleteId);

    /**
     * Exige que el usuario actual sea coach ACTIVO del atleta indicado (para operaciones de
     * escritura como asignar programacion). Lanza {@code ForbiddenException} si no lo es.
     */
    void assertActiveCoachOf(Long athleteId);
}
