package com.jpmt.powerlab.models.domain;

 import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * RM de referencia (training max) de un atleta para un ejercicio, con fecha de vigencia.
 *
 * <p>Es un <strong>timeline fechado</strong>: no hay un único valor, sino el histórico de los
 * valores que el coach (o el atleta self-coached) ha fijado. El valor vigente a una fecha es la
 * fila con mayor {@code effectiveFrom <= fecha} (carry-forward, igual que el peso corporal). Con
 * esto, cambiar el RM a mitad de bloque o dejarlo hasta el siguiente es solo cuestión de la fecha
 * de la nueva fila; las sesiones intermedias siguen leyendo el valor anterior.</p>
 */
@Entity
@Table(name = "reference_max")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReferenceMax {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "exercise_id", nullable = false)
    private Exercise exercise;

    @Column(name = "value_kg", nullable = false)
    private Double valueKg;

    /** Vigente desde esta fecha (carry-forward hacia el futuro hasta la siguiente fila). */
    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 20)
    private ReferenceMaxSource source;

    /** Trazabilidad opcional a la serie que lo originó (cuando vino de una propuesta). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "origin_set_id")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private WorkoutSet originSet;

    /** Trazabilidad opcional al PR declarado/competición que lo originó. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "origin_pr_id")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private PersonalRecord originPr;

    @Column(name = "note", length = 255)
    private String note;

    /** Quién fijó el valor (coach o el propio atleta). */
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @Column(name = "created_at")
    private OffsetDateTime createdAt;

    @PrePersist
    void prePersist() {
        if (this.createdAt == null) {
            this.createdAt = OffsetDateTime.now();
        }
    }
}