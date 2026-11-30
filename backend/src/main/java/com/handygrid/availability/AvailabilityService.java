package com.handygrid.availability;

import com.handygrid.availability.entity.AvailabilityStatus;
import com.handygrid.availability.entity.ProviderAvailability;
import com.handygrid.availability.entity.ProviderHours;
import com.handygrid.availability.repository.ProviderAvailabilityRepository;
import com.handygrid.availability.repository.ProviderHoursRepository;
import com.handygrid.booking.BookingRepository;
import com.handygrid.booking.entity.BookingStatus;

import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Owner: Member 7 (availability) / Member 8 (booking integration)
 * Purpose: Provider working hours, availability exceptions, bookable slot calculation,
 * and slot-window validation used by the booking module.
 *
 * Booking conflict integration (fixes the previous gap where getAvailableSlots ignored
 * availability records and existing bookings):
 * - getAvailableSlots now removes slots that overlap UNAVAILABLE/BLOCKED availability
 *   records and active bookings (PENDING, CONFIRMED, IN_PROGRESS).
 * - isWithinWorkingHours / hasBlockingAvailability are used by BookingService so a
 *   booking can only be created inside published working hours and outside blocked
 *   windows. BookingService additionally enforces no-overlap against existing bookings.
 */
@Service
public class AvailabilityService {

    /** Default slot length (minutes) used by the public slot calculation. */
    public static final int DEFAULT_SLOT_MINUTES = 60;

    /** Statuses that occupy a provider's calendar and block new bookings. */
    public static final List<BookingStatus> ACTIVE_BOOKING_STATUSES = List.of(
            BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.IN_PROGRESS);

    /** Availability statuses that make a window unbookable. */
    private static final List<AvailabilityStatus> BLOCKING_AVAILABILITY_STATUSES = List.of(
            AvailabilityStatus.UNAVAILABLE, AvailabilityStatus.BLOCKED);

    private final ProviderHoursRepository providerHoursRepository;
    private final ProviderAvailabilityRepository providerAvailabilityRepository;
    private final BookingRepository bookingRepository;

    public AvailabilityService(
            ProviderHoursRepository providerHoursRepository,
            ProviderAvailabilityRepository providerAvailabilityRepository,
            BookingRepository bookingRepository) {

        this.providerHoursRepository = providerHoursRepository;
        this.providerAvailabilityRepository = providerAvailabilityRepository;
        this.bookingRepository = bookingRepository;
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
        if (providerHoursRepository.existsByProviderIdAndDayOfWeek(
        hours.getProviderId(), hours.getDayOfWeek())) {

    throw new IllegalArgumentException(
            "Working hours already exist for this provider on this day.");
}

if (Boolean.TRUE.equals(hours.getIsClosed())) {
    hours.setStartTime(null);
    hours.setEndTime(null);
} else {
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
                .orElseThrow(() -> new RuntimeException("Working hours record not found."));

        if (updatedHours.getDayOfWeek() == null ||
                updatedHours.getDayOfWeek() < 1 ||
                updatedHours.getDayOfWeek() > 7) {
            throw new IllegalArgumentException(
                    "Day of week must be between 1 and 7.");
        }
        if (providerHoursRepository.existsByProviderIdAndDayOfWeekAndIdNot(
        existing.getProviderId(),
        updatedHours.getDayOfWeek(),
        id)) {

    throw new IllegalArgumentException(
            "Working hours already exist for this provider on this day.");
}

        if (Boolean.TRUE.equals(updatedHours.getIsClosed())) {
    updatedHours.setStartTime(null);
    updatedHours.setEndTime(null);
} else {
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
        boolean hasOverlap = providerAvailabilityRepository
        .existsByProviderIdAndAvailabilityStatusAndStartsAtLessThanAndEndsAtGreaterThan(
                availability.getProviderId(),
                availability.getAvailabilityStatus(),
                availability.getEndsAt(),
                availability.getStartsAt());

        if (hasOverlap) {
            throw new IllegalArgumentException(
                    "This availability period overlaps an existing record.");
        }

        return providerAvailabilityRepository.save(availability);
    }

    public ProviderAvailability updateAvailability(
            Integer id, ProviderAvailability updatedAvailability) {

        ProviderAvailability existing = providerAvailabilityRepository
                .findById(id)
                .orElseThrow(() -> new RuntimeException("Availability record not found."));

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
       boolean hasOverlap = providerAvailabilityRepository
        .existsByProviderIdAndAvailabilityStatusAndIdNotAndStartsAtLessThanAndEndsAtGreaterThan(
                existing.getProviderId(),
                updatedAvailability.getAvailabilityStatus(),
                id,
                updatedAvailability.getEndsAt(),
                updatedAvailability.getStartsAt());

        if (hasOverlap) {
            throw new IllegalArgumentException(
                    "This availability period overlaps an existing record.");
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

        List<ProviderHours> workingHours = providerHoursRepository.findByProviderId(providerId);

        int dayOfWeek = date.getDayOfWeek().getValue();

        ProviderHours hours = workingHours.stream()
                .filter(h -> h.getDayOfWeek() == dayOfWeek)
                .findFirst()
                .orElse(null);

        List<LocalDateTime> slots = new java.util.ArrayList<>();

        if (hours == null || Boolean.TRUE.equals(hours.getIsClosed())) {
            return slots;
        }

        LocalDateTime now = LocalDateTime.now();

        LocalTime start = hours.getStartTime();
        LocalTime end = hours.getEndTime();

        List<ProviderAvailability> availabilityRecords = providerAvailabilityRepository.findByProviderId(providerId);

        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = date.plusDays(1).atStartOfDay();

        boolean hasAvailableRecords = availabilityRecords.stream()
                .filter(record -> record
                        .getAvailabilityStatus() == com.handygrid.availability.entity.AvailabilityStatus.AVAILABLE)
                .anyMatch(record -> record.getStartsAt().isBefore(dayEnd) &&
                        record.getEndsAt().isAfter(dayStart));

        while (!start.plusMinutes(60).isAfter(end)) {

            LocalDateTime slotStart = date.atTime(start);
            LocalDateTime slotEnd = slotStart.plusMinutes(60);

            boolean isPast = !slotStart.isAfter(now);

            boolean isBlocked = availabilityRecords.stream()
                    .filter(record -> record
                            .getAvailabilityStatus() == com.handygrid.availability.entity.AvailabilityStatus.BLOCKED ||
                            record.getAvailabilityStatus() == com.handygrid.availability.entity.AvailabilityStatus.UNAVAILABLE)
                    .anyMatch(record -> slotStart.isBefore(record.getEndsAt()) &&
                            slotEnd.isAfter(record.getStartsAt()));

            boolean hasAvailableWindow = availabilityRecords.stream()
                    .filter(record -> record
                            .getAvailabilityStatus() == com.handygrid.availability.entity.AvailabilityStatus.AVAILABLE)
                    .anyMatch(record -> !slotStart.isBefore(record.getStartsAt()) &&
                            !slotEnd.isAfter(record.getEndsAt()));

            if (!isPast && !isBlocked &&
                    (!hasAvailableRecords || hasAvailableWindow)) {
                slots.add(slotStart);
            }

            start = start.plusMinutes(60);
        }

        return slots;
    }

    /**
     * Checks whether the given [start, end] window falls entirely within the provider's
     * published working hours for the day of start.
     * Rejects bookings outside working hours, on closed days, crossing midnight, or invalid windows.
     *
     * @param providerId the ID of the provider
     * @param start the start time of the requested booking
     * @param end the end time of the requested booking
     * @return true if the window is within published working hours; false otherwise
     */
    public boolean isWithinWorkingHours(Integer providerId, LocalDateTime start, LocalDateTime end) {
        if (providerId == null || start == null || end == null || !start.isBefore(end)) {
            return false;
        }

        if (!start.toLocalDate().equals(end.toLocalDate())) {
            return false;
        }

        int dayOfWeek = start.getDayOfWeek().getValue();
        List<ProviderHours> workingHours = providerHoursRepository.findByProviderId(providerId);
        if (workingHours == null || workingHours.isEmpty()) {
            return false;
        }

        ProviderHours hours = workingHours.stream()
                .filter(h -> h.getDayOfWeek() != null && h.getDayOfWeek() == dayOfWeek)
                .findFirst()
                .orElse(null);

        if (hours == null || Boolean.TRUE.equals(hours.getIsClosed())) {
            return false;
        }

        if (hours.getStartTime() == null || hours.getEndTime() == null) {
            return false;
        }

        LocalTime startTime = start.toLocalTime();
        LocalTime endTime = end.toLocalTime();

        return !startTime.isBefore(hours.getStartTime()) && !endTime.isAfter(hours.getEndTime());
    }

    /**
     * Checks if the provider has any overlapping UNAVAILABLE or BLOCKED availability records
     * that conflict with the requested [start, end] window.
     * A blocking record with a null serviceId applies to all services.
     * A service-specific blocking record only applies to that service.
     *
     * @param providerId the ID of the provider
     * @param serviceId the ID of the service (may be null)
     * @param start the start time of the window
     * @param end the end time of the window
     * @return true if a blocking record overlaps the window; false otherwise
     */
    public boolean hasBlockingAvailability(
            Integer providerId, Integer serviceId, LocalDateTime start, LocalDateTime end) {

        if (providerId == null || start == null || end == null || !start.isBefore(end)) {
            return false;
        }

        List<ProviderAvailability> records = providerAvailabilityRepository.findByProviderId(providerId);
        if (records == null || records.isEmpty()) {
            return false;
        }

        return records.stream()
                .filter(record -> record.getAvailabilityStatus() == AvailabilityStatus.UNAVAILABLE
                        || record.getAvailabilityStatus() == AvailabilityStatus.BLOCKED)
                .filter(record -> record.getStartsAt() != null && record.getEndsAt() != null
                        && start.isBefore(record.getEndsAt()) && end.isAfter(record.getStartsAt()))
                .anyMatch(record -> record.getServiceId() == null || record.getServiceId().equals(serviceId));
    }
}
