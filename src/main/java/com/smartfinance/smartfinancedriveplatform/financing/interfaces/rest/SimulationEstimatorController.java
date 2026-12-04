package com.smartfinance.smartfinancedriveplatform.financing.interfaces.rest;

import com.smartfinance.smartfinancedriveplatform.financing.domain.model.valueobjects.InstallmentEstimate;
import com.smartfinance.smartfinancedriveplatform.financing.domain.services.InstallmentEstimator;
import com.smartfinance.smartfinancedriveplatform.financing.interfaces.rest.resources.EstimateInstallmentResource;
import com.smartfinance.smartfinancedriveplatform.financing.interfaces.rest.resources.InstallmentEstimateResource;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public REST controller for lightweight vehicle card installment estimation without persistence (US-34).
 */
@RestController
@RequestMapping(value = "/api/v1/simulations/estimate", produces = MediaType.APPLICATION_JSON_VALUE)
public class SimulationEstimatorController {

    private final InstallmentEstimator installmentEstimator;

    public SimulationEstimatorController(InstallmentEstimator installmentEstimator) {
        this.installmentEstimator = installmentEstimator;
    }

    /**
     * POST /api/v1/simulations/estimate
     * Calculates estimated monthly installment on the fly from price, down payment %, term, and optional TEA.
     */
    @PostMapping
    public ResponseEntity<InstallmentEstimateResource> estimate(@Valid @RequestBody EstimateInstallmentResource resource) {
        InstallmentEstimate result = installmentEstimator.estimate(
                resource.vehiclePriceAmount(),
                resource.currency(),
                resource.downPaymentPercentage(),
                resource.loanTermMonths(),
                resource.annualEffectiveRate()
        );
        return ResponseEntity.ok(new InstallmentEstimateResource(
                result.currency(),
                result.vehiclePriceAmount(),
                result.downPaymentPercentage(),
                result.downPaymentAmount(),
                result.financedAmount(),
                result.loanTermMonths(),
                result.annualEffectiveRate(),
                result.estimatedMonthlyInstallment()
        ));
    }
}
