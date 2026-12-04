package com.smartfinance.smartfinancedriveplatform.financing.interfaces.rest;

import com.smartfinance.smartfinancedriveplatform.financing.application.queryservices.SimulationQueryService;
import com.smartfinance.smartfinancedriveplatform.financing.domain.model.aggregates.Simulation;
import com.smartfinance.smartfinancedriveplatform.financing.domain.model.queries.GetSimulationByIdQuery;
import com.smartfinance.smartfinancedriveplatform.financing.domain.model.valueobjects.InstallmentEstimate;
import com.smartfinance.smartfinancedriveplatform.financing.domain.model.valueobjects.SimulationId;
import com.smartfinance.smartfinancedriveplatform.financing.domain.services.InstallmentEstimator;
import com.smartfinance.smartfinancedriveplatform.financing.interfaces.rest.resources.MultiBankOfferResource;
import com.smartfinance.smartfinancedriveplatform.partners.application.queryservices.FinancialEntityQueryService;
import com.smartfinance.smartfinancedriveplatform.partners.domain.model.aggregates.FinancialEntity;
import com.smartfinance.smartfinancedriveplatform.partners.domain.model.entities.RateBenchmark;
import com.smartfinance.smartfinancedriveplatform.partners.domain.model.queries.GetAllFinancialEntitiesQuery;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * REST controller for generating multi-bank comparison offers from a saved simulation (US-26).
 */
@RestController
@RequestMapping(value = "/api/v1/simulations/{id}/multi-bank-offers", produces = MediaType.APPLICATION_JSON_VALUE)
public class MultiBankComparisonController {

    private final SimulationQueryService simulationQueryService;
    private final FinancialEntityQueryService financialEntityQueryService;
    private final InstallmentEstimator installmentEstimator;

    public MultiBankComparisonController(
            SimulationQueryService simulationQueryService,
            FinancialEntityQueryService financialEntityQueryService,
            InstallmentEstimator installmentEstimator) {
        this.simulationQueryService = simulationQueryService;
        this.financialEntityQueryService = financialEntityQueryService;
        this.installmentEstimator = installmentEstimator;
    }

    /**
     * GET /api/v1/simulations/{id}/multi-bank-offers
     * Computes comparative monthly installment offers across active financial entities.
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or @ownershipChecker.isSimulationOwner(#id, authentication)")
    public ResponseEntity<List<MultiBankOfferResource>> getMultiBankOffers(@PathVariable UUID id) {
        var simulationOpt = simulationQueryService.handle(new GetSimulationByIdQuery(new SimulationId(id)));
        if (simulationOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        Simulation sim = simulationOpt.get();
        String simCurrency = sim.getVehiclePrice().currency();

        List<FinancialEntity> entities = financialEntityQueryService.handle(new GetAllFinancialEntitiesQuery());
        List<MultiBankOfferResource> offers = entities.stream()
                .map(entity -> buildOffer(entity, sim, simCurrency))
                .sorted(Comparator.comparing(MultiBankOfferResource::estimatedMonthlyInstallment))
                .toList();

        return ResponseEntity.ok(offers);
    }

    private MultiBankOfferResource buildOffer(FinancialEntity entity, Simulation sim, String currency) {
        RateBenchmark matchingBenchmark = entity.getRateBenchmarks().stream()
                .filter(b -> b.getCurrency() != null && b.getCurrency().equalsIgnoreCase(currency))
                .findFirst()
                .orElse(entity.getRateBenchmarks().isEmpty() ? null : entity.getRateBenchmarks().get(0));

        BigDecimal tea = matchingBenchmark != null
                ? matchingBenchmark.getAnnualRate().value()
                : sim.getAnnualEffectiveRate().value();
        String sourceLabel = matchingBenchmark != null && matchingBenchmark.getSourceLabel() != null
                ? matchingBenchmark.getSourceLabel()
                : "Simulation Baseline TEA";

        InstallmentEstimate estimate = installmentEstimator.estimate(
                sim.getVehiclePrice().amount(),
                currency,
                sim.getDownPaymentPercentage().value(),
                sim.getLoanTermMonths(),
                tea
        );

        return new MultiBankOfferResource(
                entity.getId().value(),
                entity.getName(),
                estimate.annualEffectiveRate(),
                estimate.estimatedMonthlyInstallment(),
                estimate.financedAmount(),
                estimate.currency(),
                estimate.loanTermMonths(),
                sourceLabel
        );
    }
}
