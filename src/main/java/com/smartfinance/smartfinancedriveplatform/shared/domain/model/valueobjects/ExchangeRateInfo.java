package com.smartfinance.smartfinancedriveplatform.shared.domain.model.valueobjects;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Value Object representing the USD to PEN exchange rate with source metadata.
 */
public record ExchangeRateInfo(
        String baseCurrency,
        String targetCurrency,
        BigDecimal buyRate,
        BigDecimal sellRate,
        BigDecimal effectiveRate,
        String source,
        String date,
        Instant fetchedAt
) {
}
