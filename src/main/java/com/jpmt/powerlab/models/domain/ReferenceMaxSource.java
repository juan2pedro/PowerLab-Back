package com.jpmt.powerlab.models.domain;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Origen de un valor de RM de referencia (training max).
 * <ul>
 *   <li>{@code MANUAL}: el coach/atleta lo fijó a mano.</li>
 *   <li>{@code PROPOSAL}: nació al aceptar una {@link ReferenceMaxProposal}.</li>
 *   <li>{@code COMPETITION}: resultado de competición.</li>
 *   <li>{@code TEST}: toma de marcas / test de 1RM.</li>
 *   <li>{@code SEED}: valor migrado desde la configuración estática inicial.</li>
 * </ul>
 */
@Schema(enumAsRef = true)
public enum ReferenceMaxSource {
    MANUAL, PROPOSAL, COMPETITION, TEST, SEED
}
