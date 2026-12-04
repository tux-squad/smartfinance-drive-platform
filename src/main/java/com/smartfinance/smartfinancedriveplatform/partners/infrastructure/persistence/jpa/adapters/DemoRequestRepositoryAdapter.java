package com.smartfinance.smartfinancedriveplatform.partners.infrastructure.persistence.jpa.adapters;

import com.smartfinance.smartfinancedriveplatform.partners.domain.model.aggregates.DemoRequest;
import com.smartfinance.smartfinancedriveplatform.partners.domain.repositories.DemoRequestRepository;
import com.smartfinance.smartfinancedriveplatform.partners.infrastructure.persistence.jpa.entities.DemoRequestJPAEntity;
import com.smartfinance.smartfinancedriveplatform.partners.infrastructure.persistence.jpa.repositories.SpringDataDemoRequestRepository;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Persistence adapter implementing {@link DemoRequestRepository} via Spring Data JPA.
 */
@Component
public class DemoRequestRepositoryAdapter implements DemoRequestRepository {

    private final SpringDataDemoRequestRepository repository;

    public DemoRequestRepositoryAdapter(SpringDataDemoRequestRepository repository) {
        this.repository = repository;
    }

    @Override
    public DemoRequest save(DemoRequest demoRequest) {
        DemoRequestJPAEntity entity = new DemoRequestJPAEntity();
        entity.setId(demoRequest.getId());
        entity.setContactName(demoRequest.getContactName());
        entity.setDealershipName(demoRequest.getDealershipName());
        entity.setDealershipType(demoRequest.getDealershipType());
        entity.setEmail(demoRequest.getEmail());
        entity.setPhone(demoRequest.getPhone());
        entity.setPlanId(demoRequest.getPlanId());
        entity.setNotes(demoRequest.getNotes());
        entity.setStatus(demoRequest.getStatus());
        entity.setCreatedAt(demoRequest.getCreatedAt());
        return toDomain(repository.save(entity));
    }

    @Override
    public List<DemoRequest> findAll() {
        return repository.findAll().stream()
                .map(this::toDomain)
                .toList();
    }

    private DemoRequest toDomain(DemoRequestJPAEntity entity) {
        return new DemoRequest(
                entity.getId(),
                entity.getContactName(),
                entity.getDealershipName(),
                entity.getDealershipType(),
                entity.getEmail(),
                entity.getPhone(),
                entity.getPlanId(),
                entity.getNotes(),
                entity.getStatus(),
                entity.getCreatedAt()
        );
    }
}
