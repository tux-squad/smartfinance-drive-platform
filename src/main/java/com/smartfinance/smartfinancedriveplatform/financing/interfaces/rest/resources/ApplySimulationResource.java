package com.smartfinance.smartfinancedriveplatform.financing.interfaces.rest.resources;

import java.util.UUID;

/**
 * Optional REST Request resource when applying for credit from a saved simulation (US-26).
 */
public record ApplySimulationResource(
        UUID financialEntityId,
        Boolean sandbox
) {
}
