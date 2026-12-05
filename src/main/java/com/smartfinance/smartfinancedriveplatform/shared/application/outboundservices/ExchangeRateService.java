package com.smartfinance.smartfinancedriveplatform.shared.application.outboundservices;

import com.smartfinance.smartfinancedriveplatform.shared.domain.model.valueobjects.ExchangeRateInfo;

/**
 * Outbound service port for retrieving live USD/PEN exchange rates with safe fallback.
 */
public interface ExchangeRateService {

    /**
     * Retrieves the current USD to PEN exchange rate.
     *
     * @return The resolved {@link ExchangeRateInfo}.
     */
    ExchangeRateInfo getUsdToPenRate();
}
