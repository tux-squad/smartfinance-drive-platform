package com.smartfinance.smartfinancedriveplatform.partners.infrastructure.persistence.jpa.adapters;

import com.smartfinance.smartfinancedriveplatform.partners.domain.model.aggregates.Dealership;
import com.smartfinance.smartfinancedriveplatform.partners.domain.model.valueobjects.DealershipId;
import com.smartfinance.smartfinancedriveplatform.partners.domain.repositories.DealershipRepository;
import com.smartfinance.smartfinancedriveplatform.partners.infrastructure.persistence.jpa.assemblers.DealershipPersistenceAssembler;
import com.smartfinance.smartfinancedriveplatform.partners.infrastructure.persistence.jpa.entities.DealershipPersistenceEntity;
import com.smartfinance.smartfinancedriveplatform.partners.infrastructure.persistence.jpa.repositories.SpringDataDealershipRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Adapter implementing DealershipRepository delegating to Spring Data JPA.
 */
@Component
public class DealershipRepositoryAdapter implements DealershipRepository {

    private final SpringDataDealershipRepository repository;

    public DealershipRepositoryAdapter(SpringDataDealershipRepository repository) {
        this.repository = repository;
    }

    @Override
    public Dealership save(Dealership dealership) {
        DealershipPersistenceEntity existing = repository.findById(dealership.getId().value()).orElse(null);
        DealershipPersistenceEntity entityToSave = DealershipPersistenceAssembler.toEntity(dealership, existing);
        DealershipPersistenceEntity saved = repository.save(entityToSave);
        return DealershipPersistenceAssembler.toDomain(saved);
    }

    @Override
    public Optional<Dealership> findById(DealershipId id) {
        return repository.findById(id.value()).map(DealershipPersistenceAssembler::toDomain);
    }

    @Override
    public Optional<Dealership> findByUserId(String userId) {
        return repository.findByUserId(userId).map(DealershipPersistenceAssembler::toDomain);
    }

    @Override
    public Optional<Dealership> findByRuc(String ruc) {
        return repository.findByRuc(ruc).map(DealershipPersistenceAssembler::toDomain);
    }

    @Override
    public Optional<Dealership> findByName(String name) {
        return repository.findByName(name).map(DealershipPersistenceAssembler::toDomain);
    }

    @Override
    public boolean existsByRuc(String ruc) {
        return repository.existsByRuc(ruc);
    }

    @Override
    public boolean existsByName(String name) {
        return repository.existsByName(name);
    }

    @Override
    public Page<Dealership> findAll(String search, Pageable pageable) {
        if (search == null || search.isBlank()) {
            return repository.findByActiveTrue(pageable).map(DealershipPersistenceAssembler::toDomain);
        }
        return repository.findAllActiveWithSearch(search.trim(), pageable).map(DealershipPersistenceAssembler::toDomain);
    }

    @Override
    public boolean existsById(DealershipId id) {
        return repository.existsById(id.value());
    }

    @Override
    public long count() {
        return repository.count();
    }

    @Override
    public int countByActive(boolean active) {
        return repository.countByActive(active);
    }
}
