package com.jpmt.powerlab.models.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Sugerencia pendiente de subir el RM de referencia de un atleta: nace cuando el e1RM de una serie de
 * trabajo supera el RM vigente. No cambia nada por sí sola; el coach la resuelve (aplicar / ignorar).
 * Hay como mucho una {@code PENDING} por (atleta, ejercicio): una nueva más alta supersede a la anterior.
 */
@Entity
@Table(name = "reference_max_proposal")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReferenceMaxProposal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "exercise_id", nullable = false)
    private Exercise exercise;

    /** RM vigente al detectar (null si el atleta aún no tenía uno). */
    @Column(name = "current_reference_kg")
    private Double currentReferenceKg;

    /** e1RM que batió el vigente, redondeado. */
    @Column(name = "suggested_kg", nullable = false)
    private Double suggestedKg;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "source_set_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private WorkoutSet sourceSet;

    @Column(name = "detected_on", nullable = false)
    private LocalDate detectedOn;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ProposalStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_by")
    private User resolvedBy;

    @Column(name = "resolved_at")
    private OffsetDateTime resolvedAt;

    /** La fila de reference_max creada al aplicar (null mientras no se aplique). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "applied_reference_id")
    private ReferenceMax appliedReference;
}
