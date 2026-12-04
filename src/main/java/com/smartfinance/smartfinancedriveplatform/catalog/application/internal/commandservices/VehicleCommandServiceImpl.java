package com.smartfinance.smartfinancedriveplatform.catalog.application.internal.commandservices;

import com.smartfinance.smartfinancedriveplatform.catalog.application.commandservices.VehicleCommandService;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.aggregates.Vehicle;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.aggregates.VehicleActionLog;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.commands.CreateVehicleCommand;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.commands.DeleteVehicleCommand;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.commands.UpdateVehicleCommand;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.commands.UpdateVehicleStatusCommand;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.valueobjects.VehicleId;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.repositories.VehicleActionLogRepository;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.repositories.VehicleRepository;
import com.smartfinance.smartfinancedriveplatform.shared.domain.exceptions.DomainValidationException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/**
 * Implementation of VehicleCommandService application service.
 * Handles database transaction management and wraps validation/aggregate creation.
 */
@Service
public class VehicleCommandServiceImpl implements VehicleCommandService {

    private final VehicleRepository vehicleRepository;
    private final VehicleActionLogRepository actionLogRepository;

    @Autowired
    public VehicleCommandServiceImpl(
            VehicleRepository vehicleRepository,
            ObjectProvider<VehicleActionLogRepository> actionLogRepositoryProvider) {
        this.vehicleRepository = vehicleRepository;
        this.actionLogRepository = actionLogRepositoryProvider != null ? actionLogRepositoryProvider.getIfAvailable() : null;
    }

    public VehicleCommandServiceImpl(VehicleRepository vehicleRepository) {
        this.vehicleRepository = vehicleRepository;
        this.actionLogRepository = null;
    }

    @Override
    @Transactional
    public Optional<Vehicle> handle(CreateVehicleCommand command) {
        Vehicle vehicle = new Vehicle(
            command.userId(),
            command.financialEntityId(),
            command.brand(),
            command.model(),
            command.manufactureYear(),
            command.condition(),
            command.price(),
            command.imagePath(),
            command.status(),
            command.mileage(),
            command.transmission(),
            command.engine(),
            command.traction(),
            command.images()
        );
        Vehicle savedVehicle = vehicleRepository.save(vehicle);
        return Optional.of(savedVehicle);
    }

    @Override
    @Transactional
    public Optional<Vehicle> handle(UpdateVehicleCommand command) {
        var vehicleOpt = vehicleRepository.findById(command.vehicleId());
        if (vehicleOpt.isEmpty()) {
            return Optional.empty();
        }
        Vehicle vehicle = vehicleOpt.get();
        String previousPrice = vehicle.getPrice() != null ? vehicle.getPrice().amount().toPlainString() : null;
        vehicle.updateDetails(
            command.financialEntityId(),
            command.brand(),
            command.model(),
            command.manufactureYear(),
            command.condition(),
            command.price(),
            command.imagePath(),
            command.status(),
            command.mileage(),
            command.transmission(),
            command.engine(),
            command.traction(),
            command.images()
        );
        Vehicle savedVehicle = vehicleRepository.save(vehicle);
        String newPrice = savedVehicle.getPrice() != null ? savedVehicle.getPrice().amount().toPlainString() : null;
        if (actionLogRepository != null && previousPrice != null && !previousPrice.equals(newPrice)) {
            actionLogRepository.save(new VehicleActionLog(
                    null, savedVehicle.getId().value(), "PRICE_UPDATED",
                    previousPrice, newPrice, null, Instant.now()
            ));
        }
        return Optional.of(savedVehicle);
    }

    @Override
    @Transactional
    public Optional<Vehicle> handle(UpdateVehicleStatusCommand command) {
        var vehicleOpt = vehicleRepository.findById(command.vehicleId());
        if (vehicleOpt.isEmpty()) {
            return Optional.empty();
        }
        Vehicle vehicle = vehicleOpt.get();
        String previousStatus = vehicle.getStatus();
        vehicle.updateStatus(command.status());
        Vehicle savedVehicle = vehicleRepository.save(vehicle);
        if (actionLogRepository != null) {
            Long daysOnLot = null;
            if ("SOLD".equalsIgnoreCase(savedVehicle.getStatus()) && savedVehicle.getCreatedAt() != null) {
                daysOnLot = Math.max(0L, ChronoUnit.DAYS.between(savedVehicle.getCreatedAt(), Instant.now()));
            }
            actionLogRepository.save(new VehicleActionLog(
                    null, savedVehicle.getId().value(), "STATUS_UPDATED",
                    previousStatus, savedVehicle.getStatus(), daysOnLot, Instant.now()
            ));
        }
        return Optional.of(savedVehicle);
    }

    @Override
    @Transactional
    public Optional<Vehicle> addGalleryImage(VehicleId vehicleId, String imageUrl) {
        var vehicleOpt = vehicleRepository.findById(vehicleId);
        if (vehicleOpt.isEmpty()) {
            return Optional.empty();
        }
        Vehicle vehicle = vehicleOpt.get();
        vehicle.addImage(imageUrl);
        if (vehicle.getImagePath() == null || vehicle.getImagePath().isBlank()) {
            vehicle.setImagePath(imageUrl);
        }
        Vehicle savedVehicle = vehicleRepository.save(vehicle);
        return Optional.of(savedVehicle);
    }

    @Override
    @Transactional
    public void handle(DeleteVehicleCommand command) {
        if (!vehicleRepository.existsById(command.vehicleId())) {
            throw new DomainValidationException("catalog.error.vehicle.notFound");
        }
        vehicleRepository.deleteById(command.vehicleId());
    }
}

