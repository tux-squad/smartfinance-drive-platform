package com.smartfinance.smartfinancedriveplatform.billing.interfaces.rest.transform;

import com.smartfinance.smartfinancedriveplatform.billing.domain.model.aggregates.Plan;
import com.smartfinance.smartfinancedriveplatform.billing.interfaces.rest.resources.PlanResource;

import java.util.List;

public class PlanResourceFromEntityAssembler {
    public static PlanResource toResourceFromEntity(Plan plan) {
        if (plan == null) return null;
        List<String> benefits = List.of(
                "Up to " + (plan.getMaxVehicleListings() != null ? plan.getMaxVehicleListings() : 0) + " active vehicle listings",
                "Up to " + (plan.getMaxSimulationsPerMonth() != null ? plan.getMaxSimulationsPerMonth() : 0) + " financing simulations per month",
                "Dealership CRM, lead tracking, and weekly analytics"
        );
        return new PlanResource(
                plan.getId(),
                plan.getName(),
                plan.getDescription(),
                plan.getPrice(),
                plan.getCurrency(),
                plan.getBillingCycle(),
                plan.getMaxVehicleListings(),
                plan.getMaxSimulationsPerMonth(),
                plan.isActive(),
                plan.getStripePriceId(),
                30,
                "30-day no-commitment pilot for verified dealerships",
                benefits
        );
    }
}
