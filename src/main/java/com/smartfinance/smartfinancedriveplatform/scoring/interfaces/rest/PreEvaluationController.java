package com.smartfinance.smartfinancedriveplatform.scoring.interfaces.rest;

import com.smartfinance.smartfinancedriveplatform.profiles.application.queryservices.ProfileQueryService;
import com.smartfinance.smartfinancedriveplatform.profiles.domain.model.aggregates.Profile;
import com.smartfinance.smartfinancedriveplatform.profiles.domain.model.queries.GetProfileByUserIdQuery;
import com.smartfinance.smartfinancedriveplatform.profiles.domain.model.valueobjects.UserId;
import com.smartfinance.smartfinancedriveplatform.scoring.domain.model.valueobjects.BorrowingCapacity;
import com.smartfinance.smartfinancedriveplatform.scoring.domain.services.PreEvaluationCalculator;
import com.smartfinance.smartfinancedriveplatform.scoring.interfaces.rest.resources.PreEvaluateCreditScoreResource;
import com.smartfinance.smartfinancedriveplatform.scoring.interfaces.rest.resources.PreEvaluationResource;
import com.smartfinance.smartfinancedriveplatform.shared.domain.exceptions.DomainValidationException;
import com.smartfinance.smartfinancedriveplatform.shared.infrastructure.security.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * REST controller for standalone pre-evaluation (US-23, US-24) with automatic Profile preload (US-44).
 */
@RestController
@RequestMapping(value = "/api/v1/credit-scores/pre-evaluate", produces = "application/json")
public class PreEvaluationController {

    private final PreEvaluationCalculator preEvaluationCalculator;
    private final ProfileQueryService profileQueryService;

    public PreEvaluationController(
            PreEvaluationCalculator preEvaluationCalculator,
            ProfileQueryService profileQueryService) {
        this.preEvaluationCalculator = preEvaluationCalculator;
        this.profileQueryService = profileQueryService;
    }

    /**
     * GET /api/v1/credit-scores/pre-evaluate
     * Computes pre-evaluation directly from the authenticated user's Profile (US-44).
     */
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<PreEvaluationResource> getPreloadedPreEvaluation() {
        return ResponseEntity.ok(evaluateWithProfile(null));
    }

    /**
     * POST /api/v1/credit-scores/pre-evaluate
     * Computes pre-evaluation borrowing capacity and 30%-capped recommended installment before simulating.
     */
    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<PreEvaluationResource> preEvaluate(
            @Valid @RequestBody(required = false) PreEvaluateCreditScoreResource resource) {
        return ResponseEntity.ok(evaluateWithProfile(resource));
    }

    private PreEvaluationResource evaluateWithProfile(PreEvaluateCreditScoreResource resource) {
        String currentUserId = SecurityUtils.getRequiredCurrentUserId();
        Optional<Profile> profileOpt = profileQueryService.handle(new GetProfileByUserIdQuery(new UserId(currentUserId)));

        boolean preloaded = profileOpt.isPresent();
        String nationalId = profileOpt.map(Profile::getNationalId).orElse(null);

        BigDecimal income = (resource != null && resource.monthlyIncomeAmount() != null)
                ? resource.monthlyIncomeAmount()
                : profileOpt.map(p -> p.getMonthlyIncome().amount())
                        .orElseThrow(() -> new DomainValidationException("scoring.error.monthlyIncome.required"));

        String currency = (resource != null && resource.currency() != null && !resource.currency().isBlank())
                ? resource.currency()
                : profileOpt.map(p -> p.getMonthlyIncome().currency()).orElse("PEN");

        BigDecimal debts = resource != null ? resource.monthlyDebtsAmount() : BigDecimal.ZERO;
        Integer termMonths = resource != null ? resource.termMonths() : null;
        BigDecimal annualRate = resource != null ? resource.annualEffectiveRate() : null;

        BorrowingCapacity capacity = preEvaluationCalculator.calculate(income, debts, currency, termMonths, annualRate);
        return new PreEvaluationResource(
                preloaded,
                nationalId,
                capacity.currency(),
                capacity.monthlyIncome(),
                capacity.monthlyDebts(),
                capacity.recommendedInstallment(),
                capacity.maxBorrowingCapacity(),
                capacity.dtiRatio(),
                capacity.numericScore(),
                capacity.riskTier(),
                capacity.overIndebted()
        );
    }
}
