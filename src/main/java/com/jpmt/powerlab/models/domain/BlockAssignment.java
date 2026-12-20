package com.jpmt.powerlab.models.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import static jakarta.persistence.FetchType.LAZY;

@Entity
@Table(name = "block_assignment")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BlockAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Bloque de la biblioteca del coach del que salio la copia (trazabilidad / re-copia futura). */
    @ManyToOne(fetch = LAZY, optional = false)
    @JoinColumn(name = "source_block_id", nullable = false)
    private Block sourceBlock;

    /** La copia que ejecuta el atleta (owner = athlete). */
    @ManyToOne(fetch = LAZY, optional = false)
    @JoinColumn(name = "assigned_block_id", nullable = false)
    private Block assignedBlock;

    @ManyToOne(fetch = LAZY, optional = false)
    @JoinColumn(name = "athlete_id", nullable = false)
    private User athlete;

    @ManyToOne(fetch = LAZY, optional = false)
    @JoinColumn(name = "assigned_by_id", nullable = false)
    private User assignedBy;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "start_week", nullable = false)
    @Builder.Default
    private Integer startWeek = 1;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AssignmentStatus status;

    @Column(name = "created_at")
    private OffsetDateTime createdAt;

    /** Ultima propagacion del maestro a esta copia. Se compara con {@code sourceBlock.contentUpdatedAt}. */
    @Column(name = "last_propagated_at")
    private OffsetDateTime lastPropagatedAt;

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now();
        }
        if (lastPropagatedAt == null) {
            lastPropagatedAt = createdAt;
        }
        if (startWeek == null) {
            startWeek = 1;
        }
    }
}
