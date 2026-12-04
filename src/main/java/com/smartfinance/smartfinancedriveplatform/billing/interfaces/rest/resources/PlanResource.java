package com.smartfinance.smartfinancedriveplatform.billing.interfaces.rest.resources;

import com.smartfinance.smartfinancedriveplatform.billing.domain.model.valueobjects.BillingCycle;

import java.math.BigDecimal;
import java.util.List;

public record PlanResource(
        Long id,
        String name,
        String description,
        BigDecimal price,
        String currency,
        BillingCycle billingCycle,
        Integer maxVehicleListings,
        Integer maxSimulationsPerMonth,
        boolean active,
        String stripePriceId,
        int pilotDays,
        String pilotTerms,
        List<String> benefits
) {
    public PlanResource(
            Long id, String name, String description, BigDecimal price, String currency,
            BillingCycle billingCycle, Integer maxVehicleListings, Integer maxSimulationsPerMonth,
            boolean active, String stripePriceId) {
        this(id, name, description, price, currency, billingCycle, maxVehicleListings,
                maxSimulationsPerMonth, active, stripePriceId, 30,
                "30-day no-commitment pilot for verified dealerships", List.of());
    }
}
