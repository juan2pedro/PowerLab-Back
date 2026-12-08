package com.jpmt.powerlab.models.domain;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(enumAsRef = true, description = "Modo de propagacion de cambios del bloque maestro a la copia del atleta")
public enum PropagationMode {
    /** Refresca la prescripcion de TODOS los dias, incluidos los ya ejecutados (sin perder lo logueado). */
    FULL,
    /** Refresca solo los dias que el atleta aun no ha ejecutado. */
    FUTURE_ONLY
}
