package com.jpmt.powerlab.models.domain;

/** Procedencia de un bloque de la biblioteca de un usuario. */
public enum BlockOrigin {
    /** Creado por el propio usuario. */
    OWN,
    /** Copia recibida de un coach (copy-on-assign). */
    ASSIGNED
}
