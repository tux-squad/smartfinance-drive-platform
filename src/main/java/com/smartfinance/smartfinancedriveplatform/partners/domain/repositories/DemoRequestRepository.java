package com.smartfinance.smartfinancedriveplatform.partners.domain.repositories;

import com.smartfinance.smartfinancedriveplatform.partners.domain.model.aggregates.DemoRequest;

import java.util.List;

/**
 * Domain repository port for B2B {@link DemoRequest} entities.
 */
public interface DemoRequestRepository {

    DemoRequest save(DemoRequest demoRequest);

    List<DemoRequest> findAll();
}
