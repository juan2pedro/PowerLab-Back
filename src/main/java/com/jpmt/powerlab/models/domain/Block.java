package com.jpmt.powerlab.models.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "block")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Block {
    @Id
    @Column(nullable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    private OffsetDateTime createdAt;

    /** Null = activo. Fecha en que el bloque se archivo (biblioteca: seccion "Terminados"). */
    @Column(name = "archived_at")
    private OffsetDateTime archivedAt;

    /**
     * Ultima vez que cambio el CONTENIDO del bloque (dias/sets), no su nombre/notas. Sirve para
     * detectar "cambios sin propagar": una asignacion con {@code lastPropagatedAt < contentUpdatedAt}
     * tiene cambios pendientes.
     */
    @Column(name = "content_updated_at")
    private OffsetDateTime contentUpdatedAt;

    /** Marca el bloque como modificado en su contenido (dias/sets). Lo llama el guard de escritura. */
    public void touchContent() {
        this.contentUpdatedAt = OffsetDateTime.now();
    }

    @PrePersist
    void prePersist() {
        OffsetDateTime now = OffsetDateTime.now();
        this.createdAt = now;
        if (this.contentUpdatedAt == null) {
            this.contentUpdatedAt = now;
        }
    }
}
