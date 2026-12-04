package com.smartfinance.smartfinancedriveplatform.catalog.infrastructure.persistence.jpa.specifications;

import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.queries.GetAllVehiclesQuery;
import com.smartfinance.smartfinancedriveplatform.catalog.infrastructure.persistence.jpa.entities.VehiclePersistenceEntity;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * Specifications builder for dynamic filtering of VehiclePersistenceEntity.
 */
public class VehicleSpecification {

    public static Specification<VehiclePersistenceEntity> withFilter(GetAllVehiclesQuery query) {
        return (root, criteriaQuery, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.notEqual(cb.upper(root.get("status")), "SOLD"));

            if (query == null) {
                return cb.and(predicates.toArray(new Predicate[0]));
            }

            if (query.brand() != null && !query.brand().isBlank()) {
                String safeBrand = escapeLikePattern(query.brand());
                predicates.add(cb.like(cb.lower(root.get("brand")), "%" + safeBrand + "%", '\\'));
            }

            if (query.model() != null && !query.model().isBlank()) {
                String safeModel = escapeLikePattern(query.model());
                predicates.add(cb.like(cb.lower(root.get("model")), "%" + safeModel + "%", '\\'));
            }

            if (query.minPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), query.minPrice()));
            }

            if (query.maxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), query.maxPrice()));
            }

            if (query.minYear() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("manufactureYear"), query.minYear()));
            }

            if (query.maxYear() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("manufactureYear"), query.maxYear()));
            }

            if (query.condition() != null && !query.condition().isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("condition")), query.condition().trim().toUpperCase()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static String escapeLikePattern(String text) {
        if (text == null) {
            return "";
        }
        return text.trim()
                .toLowerCase()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
