package com.smartfinance.smartfinancedriveplatform.shared.interfaces.rest;

import com.smartfinance.smartfinancedriveplatform.shared.application.outboundservices.ExchangeRateService;
import com.smartfinance.smartfinancedriveplatform.shared.domain.model.valueobjects.ExchangeRateInfo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public REST controller exposing the live USD to PEN exchange rate (SUNAT / fallback).
 */
@RestController
@RequestMapping(value = "/api/v1/exchange-rate", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Exchange Rate", description = "Live USD/PEN exchange rate endpoints")
public class ExchangeRateController {

    private final ExchangeRateService exchangeRateService;

    public ExchangeRateController(ExchangeRateService exchangeRateService) {
        this.exchangeRateService = exchangeRateService;
    }

    /**
     * GET /api/v1/exchange-rate
     * Returns the current USD to PEN exchange rate (buy, sell, effective, source, date).
     */
    @GetMapping
    @Operation(summary = "Get live USD to PEN exchange rate",
            description = "Retrieves the cached live SUNAT USD/PEN exchange rate with free fallback.")
    public ResponseEntity<ExchangeRateInfo> getUsdToPenExchangeRate() {
        return ResponseEntity.ok(exchangeRateService.getUsdToPenRate());
    }
}
