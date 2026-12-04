package com.smartfinance.smartfinancedriveplatform.analytics.application.internal.queryservices;

import com.smartfinance.smartfinancedriveplatform.analytics.interfaces.rest.resources.DealerVehicleMetricResource;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.aggregates.Vehicle;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.valueobjects.UserId;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.repositories.VehicleRepository;
import com.smartfinance.smartfinancedriveplatform.crm.domain.model.aggregates.Prospect;
import com.smartfinance.smartfinancedriveplatform.crm.domain.model.aggregates.TestDrive;
import com.smartfinance.smartfinancedriveplatform.crm.domain.repositories.ProspectRepository;
import com.smartfinance.smartfinancedriveplatform.crm.domain.repositories.TestDriveRepository;
import com.smartfinance.smartfinancedriveplatform.financing.domain.model.aggregates.CreditApplication;
import com.smartfinance.smartfinancedriveplatform.financing.domain.model.aggregates.Simulation;
import com.smartfinance.smartfinancedriveplatform.financing.domain.repositories.CreditApplicationRepository;
import com.smartfinance.smartfinancedriveplatform.financing.domain.repositories.SimulationRepository;
import com.smartfinance.smartfinancedriveplatform.partners.domain.repositories.DealershipRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Application service aggregating real per-vehicle simulations, leads, test drives, and credit applications (US-30).
 */
@Service
public class DealerVehicleInsightsService {

    private final VehicleRepository vehicleRepository;
    private final SimulationRepository simulationRepository;
    private final ProspectRepository prospectRepository;
    private final TestDriveRepository testDriveRepository;
    private final CreditApplicationRepository creditApplicationRepository;
    private final DealershipRepository dealershipRepository;

    public DealerVehicleInsightsService(
            VehicleRepository vehicleRepository,
            SimulationRepository simulationRepository,
            ProspectRepository prospectRepository,
            TestDriveRepository testDriveRepository,
            CreditApplicationRepository creditApplicationRepository,
            DealershipRepository dealershipRepository) {
        this.vehicleRepository = vehicleRepository;
        this.simulationRepository = simulationRepository;
        this.prospectRepository = prospectRepository;
        this.testDriveRepository = testDriveRepository;
        this.creditApplicationRepository = creditApplicationRepository;
        this.dealershipRepository = dealershipRepository;
    }

    @Transactional(readOnly = true)
    public List<DealerVehicleMetricResource> getMetricsForDealer(String dealerUserId) {
        List<Vehicle> vehicles = vehicleRepository.findAllByUserId(new UserId(dealerUserId));
        if (vehicles.isEmpty()) {
            return List.of();
        }

        List<UUID> vehicleIds = vehicles.stream().map(v -> v.getId().value()).toList();
        var vehicleIdSet = vehicleIds.stream().map(UUID::toString).collect(Collectors.toSet());

        Map<String, Long> simulationsByVehicle = simulationRepository.findAll().stream()
                .filter(s -> s.getVehicleId() != null && vehicleIdSet.contains(s.getVehicleId()))
                .collect(Collectors.groupingBy(Simulation::getVehicleId, Collectors.counting()));

        Map<UUID, Long> leadsByVehicle = prospectRepository.findAllByDealerUserId(dealerUserId).stream()
                .filter(p -> p.getInterestedVehicleId() != null)
                .collect(Collectors.groupingBy(Prospect::getInterestedVehicleId, Collectors.counting()));

        Map<UUID, Long> applicationsByVehicle = creditApplicationRepository.findAllByVehicleIdIn(vehicleIds).stream()
                .collect(Collectors.groupingBy(CreditApplication::getVehicleId, Collectors.counting()));

        Map<UUID, Long> testDrivesByVehicle = dealershipRepository.findByUserId(dealerUserId)
                .map(d -> testDriveRepository.findAllByDealershipId(d.getId().value()).stream()
                        .filter(td -> !"CANCELLED".equalsIgnoreCase(td.getStatus()))
                        .collect(Collectors.groupingBy(TestDrive::getVehicleId, Collectors.counting())))
                .orElse(Map.of());

        return vehicles.stream()
                .map(v -> {
                    UUID vid = v.getId().value();
                    return new DealerVehicleMetricResource(
                            vid,
                            v.getBrand(),
                            v.getModel(),
                            v.getManufactureYear(),
                            v.getStatus(),
                            simulationsByVehicle.getOrDefault(vid.toString(), 0L),
                            leadsByVehicle.getOrDefault(vid, 0L),
                            testDrivesByVehicle.getOrDefault(vid, 0L),
                            applicationsByVehicle.getOrDefault(vid, 0L)
                    );
                })
                .toList();
    }
}
