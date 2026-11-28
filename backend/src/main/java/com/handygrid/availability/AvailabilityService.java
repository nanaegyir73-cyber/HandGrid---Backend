package com.handygrid.availability;

import com.handygrid.availability.entity.ProviderHours;
import com.handygrid.availability.entity.ProviderAvailability;
import com.handygrid.availability.repository.ProviderHoursRepository;
import com.handygrid.availability.repository.ProviderAvailabilityRepository;

import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AvailabilityService {

    private final ProviderHoursRepository providerHoursRepository;
    private final ProviderAvailabilityRepository providerAvailabilityRepository;

    public AvailabilityService(
            ProviderHoursRepository providerHoursRepository,
            ProviderAvailabilityRepository providerAvailabilityRepository) {

        this.providerHoursRepository = providerHoursRepository;
        this.providerAvailabilityRepository = providerAvailabilityRepository;
    }

    // Retrieve a provider's working hours
    public List<ProviderHours> getProviderHours(Integer providerId) {
        return providerHoursRepository.findByProviderId(providerId);
    }

    // Create or update a provider's working hours
    public ProviderHours saveProviderHours(ProviderHours hours) {

        if (hours.getProviderId() == null) {
            throw new IllegalArgumentException("Provider ID is required.");
        }

        if (hours.getDayOfWeek() == null ||
                hours.getDayOfWeek() < 1 ||
                hours.getDayOfWeek() > 7) {
            throw new IllegalArgumentException(
                    "Day of week must be between 1 and 7.");
        }

        if (!Boolean.TRUE.equals(hours.getIsClosed())) {
            if (hours.getStartTime() == null ||
                    hours.getEndTime() == null ||
                    !hours.getStartTime().isBefore(hours.getEndTime())) {

                throw new IllegalArgumentException(
                        "Opening time must be earlier than closing time.");
            }
        }

        return providerHoursRepository.save(hours);
    }
public ProviderHours updateProviderHours(
        Integer id, ProviderHours updatedHours) {

    ProviderHours existing = providerHoursRepository.findById(id)
            .orElseThrow(() ->
                    new RuntimeException("Working hours record not found."));

    if (updatedHours.getDayOfWeek() == null ||
            updatedHours.getDayOfWeek() < 1 ||
            updatedHours.getDayOfWeek() > 7) {
        throw new IllegalArgumentException(
                "Day of week must be between 1 and 7.");
    }

    if (!Boolean.TRUE.equals(updatedHours.getIsClosed())) {
        if (updatedHours.getStartTime() == null ||
                updatedHours.getEndTime() == null ||
                !updatedHours.getStartTime()
                        .isBefore(updatedHours.getEndTime())) {
            throw new IllegalArgumentException(
                    "Opening time must be earlier than closing time.");
        }
    }

    existing.setDayOfWeek(updatedHours.getDayOfWeek());
    existing.setStartTime(updatedHours.getStartTime());
    existing.setEndTime(updatedHours.getEndTime());
    existing.setIsClosed(updatedHours.getIsClosed());

    return providerHoursRepository.save(existing);
}
    // Retrieve a provider's availability records
    public List<ProviderAvailability> getProviderAvailability(Integer providerId) {
        return providerAvailabilityRepository.findByProviderId(providerId);
    }

    // Create a new availability record
    public ProviderAvailability saveAvailability(ProviderAvailability availability) {

        if (availability.getProviderId() == null) {
            throw new IllegalArgumentException("Provider ID is required.");
        }

        if (availability.getStartsAt() == null ||
                availability.getEndsAt() == null ||
                !availability.getStartsAt().isBefore(availability.getEndsAt())) {

            throw new IllegalArgumentException(
                    "Start time must be earlier than end time.");
        }

        if (availability.getStartsAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "Availability cannot start in the past.");
        }

        if (availability.getAvailabilityStatus() == null) {
            throw new IllegalArgumentException(
                    "Availability status is required.");
        }

        return providerAvailabilityRepository.save(availability);
    }
    public ProviderAvailability updateAvailability(
        Integer id, ProviderAvailability updatedAvailability) {

    ProviderAvailability existing = providerAvailabilityRepository
            .findById(id)
            .orElseThrow(() ->
                    new RuntimeException("Availability record not found."));

    if (updatedAvailability.getStartsAt() == null ||
            updatedAvailability.getEndsAt() == null ||
            !updatedAvailability.getStartsAt()
                    .isBefore(updatedAvailability.getEndsAt())) {
        throw new IllegalArgumentException(
                "Start time must be earlier than end time.");
    }

    if (updatedAvailability.getStartsAt().isBefore(LocalDateTime.now())) {
        throw new IllegalArgumentException(
                "Availability cannot start in the past.");
    }

    existing.setStartsAt(updatedAvailability.getStartsAt());
    existing.setEndsAt(updatedAvailability.getEndsAt());
    existing.setAvailabilityStatus(
            updatedAvailability.getAvailabilityStatus());
    existing.setServiceId(updatedAvailability.getServiceId());
    existing.setNote(updatedAvailability.getNote());

    return providerAvailabilityRepository.save(existing);
}

public void deleteAvailability(Integer id) {

    if (!providerAvailabilityRepository.existsById(id)) {
        throw new RuntimeException("Availability record not found.");
    }

    providerAvailabilityRepository.deleteById(id);
}
public void deleteProviderHours(Integer id) {

    if (!providerHoursRepository.existsById(id)) {
        throw new RuntimeException("Working hours record not found.");
    }

    providerHoursRepository.deleteById(id);
}
public List<LocalDateTime> getAvailableSlots(
        Integer providerId, LocalDate date) {

    List<ProviderHours> workingHours =
            providerHoursRepository.findByProviderId(providerId);

    int dayOfWeek = date.getDayOfWeek().getValue();

    ProviderHours hours = workingHours.stream()
            .filter(h -> h.getDayOfWeek() == dayOfWeek)
            .findFirst()
            .orElse(null);

    List<LocalDateTime> slots = new java.util.ArrayList<>();

    if (hours == null || Boolean.TRUE.equals(hours.getIsClosed())) {
        return slots;
    }

    LocalTime start = hours.getStartTime();
    LocalTime end = hours.getEndTime();
List<ProviderAvailability> availabilityRecords =
        providerAvailabilityRepository.findByProviderId(providerId);
    while (!start.plusMinutes(60).isAfter(end)) {

        LocalDateTime slotStart = date.atTime(start);

        if (slotStart.isAfter(LocalDateTime.now())) {
            slots.add(slotStart);
        }

        start = start.plusMinutes(60);
    }

    return slots;
}
}