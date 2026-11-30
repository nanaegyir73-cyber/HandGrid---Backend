package com.handygrid.availability;

import com.handygrid.availability.entity.AvailabilityStatus;
import com.handygrid.availability.entity.ProviderAvailability;
import com.handygrid.availability.entity.ProviderHours;
import com.handygrid.availability.repository.ProviderAvailabilityRepository;
import com.handygrid.availability.repository.ProviderHoursRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AvailabilityServiceTest {

        @Mock
        private ProviderHoursRepository providerHoursRepository;

        @Mock
        private ProviderAvailabilityRepository providerAvailabilityRepository;

        @InjectMocks
        private AvailabilityService availabilityService;

        @Test
        void shouldRetrieveProviderHours() {
                Integer providerId = 1;

                when(providerHoursRepository.findByProviderId(providerId))
                                .thenReturn(Collections.emptyList());

                List<ProviderHours> result = availabilityService.getProviderHours(providerId);

                assertNotNull(result);
                verify(providerHoursRepository).findByProviderId(providerId);
        }

        @Test
        void shouldSaveValidProviderHours() {
                ProviderHours hours = new ProviderHours();

                hours.setProviderId(1);
                hours.setDayOfWeek(1);
                hours.setStartTime(LocalTime.of(9, 0));
                hours.setEndTime(LocalTime.of(17, 0));
                hours.setIsClosed(false);

                when(providerHoursRepository.save(hours)).thenReturn(hours);

                ProviderHours result = availabilityService.saveProviderHours(hours);

                assertNotNull(result);
                verify(providerHoursRepository).save(hours);
        }

        @Test
        void shouldRejectInvalidDayOfWeek() {
                ProviderHours hours = new ProviderHours();

                hours.setProviderId(1);
                hours.setDayOfWeek(8);

                assertThrows(IllegalArgumentException.class,
                                () -> availabilityService.saveProviderHours(hours));

                verify(providerHoursRepository, never()).save(any());
        }

        @Test
        void shouldReturnEmptySlotsWhenProviderIsClosed() {
                LocalDate date = LocalDate.now().plusDays(7);

                ProviderHours hours = new ProviderHours();
                hours.setProviderId(1);
                hours.setDayOfWeek(date.getDayOfWeek().getValue());
                hours.setIsClosed(true);

                when(providerHoursRepository.findByProviderId(1))
                                .thenReturn(List.of(hours));

                List<LocalDateTime> result = availabilityService.getAvailableSlots(1, date);

                assertTrue(result.isEmpty());
        }

        @Test
        void shouldGenerateAvailableSlots() {
                LocalDate date = LocalDate.now().plusDays(7);

                ProviderHours hours = new ProviderHours();
                hours.setProviderId(1);
                hours.setDayOfWeek(date.getDayOfWeek().getValue());
                hours.setStartTime(LocalTime.of(9, 0));
                hours.setEndTime(LocalTime.of(12, 0));
                hours.setIsClosed(false);

                when(providerHoursRepository.findByProviderId(1))
                                .thenReturn(List.of(hours));

                when(providerAvailabilityRepository.findByProviderId(1))
                                .thenReturn(Collections.emptyList());

                List<LocalDateTime> result = availabilityService.getAvailableSlots(1, date);

                assertEquals(3, result.size());
                assertEquals(date.atTime(9, 0), result.get(0));
                assertEquals(date.atTime(10, 0), result.get(1));
                assertEquals(date.atTime(11, 0), result.get(2));
        }

        @Test
        void shouldExcludeBlockedSlots() {
                LocalDate date = LocalDate.now().plusDays(7);

                ProviderHours hours = new ProviderHours();
                hours.setProviderId(1);
                hours.setDayOfWeek(date.getDayOfWeek().getValue());
                hours.setStartTime(LocalTime.of(9, 0));
                hours.setEndTime(LocalTime.of(12, 0));
                hours.setIsClosed(false);

                ProviderAvailability blocked = new ProviderAvailability();
                blocked.setProviderId(1);
                blocked.setStartsAt(date.atTime(10, 0));
                blocked.setEndsAt(date.atTime(11, 0));
                blocked.setAvailabilityStatus(AvailabilityStatus.BLOCKED);

                when(providerHoursRepository.findByProviderId(1))
                                .thenReturn(List.of(hours));

                when(providerAvailabilityRepository.findByProviderId(1))
                                .thenReturn(List.of(blocked));

                List<LocalDateTime> result = availabilityService.getAvailableSlots(1, date);

                assertEquals(2, result.size());
                assertFalse(result.contains(date.atTime(10, 0)));
        }

        @Test
        void shouldRejectOverlappingAvailabilityWhenCreating() {
                ProviderAvailability availability = new ProviderAvailability();

                availability.setProviderId(1);
                availability.setStartsAt(LocalDateTime.now().plusDays(2));
                availability.setEndsAt(LocalDateTime.now().plusDays(2).plusHours(2));
                availability.setAvailabilityStatus(AvailabilityStatus.AVAILABLE);

                when(providerAvailabilityRepository
                                .existsByProviderIdAndAvailabilityStatusAndStartsAtLessThanAndEndsAtGreaterThan(
                                                eq(1),
                                                eq(AvailabilityStatus.AVAILABLE),
                                                any(LocalDateTime.class),
                                                any(LocalDateTime.class)))
                                .thenReturn(true);

                assertThrows(IllegalArgumentException.class,
                                () -> availabilityService.saveAvailability(availability));

                verify(providerAvailabilityRepository, never()).save(any());
        }

        @Test
        void shouldRejectOverlappingAvailabilityWhenUpdating() {
                Integer id = 1;

                ProviderAvailability existing = new ProviderAvailability();
                existing.setProviderId(1);

                ProviderAvailability updated = new ProviderAvailability();
                updated.setStartsAt(LocalDateTime.now().plusDays(3));
                updated.setEndsAt(LocalDateTime.now().plusDays(3).plusHours(2));
                updated.setAvailabilityStatus(AvailabilityStatus.AVAILABLE);

                when(providerAvailabilityRepository.findById(id))
                                .thenReturn(java.util.Optional.of(existing));

                when(providerAvailabilityRepository
                                .existsByProviderIdAndAvailabilityStatusAndIdNotAndStartsAtLessThanAndEndsAtGreaterThan(
                                                eq(1),
                                                eq(AvailabilityStatus.AVAILABLE),
                                                eq(id),
                                                any(LocalDateTime.class),
                                                any(LocalDateTime.class)))
                                .thenReturn(true);

                assertThrows(IllegalArgumentException.class,
                                () -> availabilityService.updateAvailability(id, updated));

                verify(providerAvailabilityRepository, never()).save(any());
        }

        @Test
        void shouldConfirmWithinWorkingHours() {
                LocalDate date = LocalDate.now().plusDays(2);
                LocalDateTime start = date.atTime(10, 0);
                LocalDateTime end = date.atTime(12, 0);

                ProviderHours hours = new ProviderHours();
                hours.setProviderId(1);
                hours.setDayOfWeek(date.getDayOfWeek().getValue());
                hours.setStartTime(LocalTime.of(9, 0));
                hours.setEndTime(LocalTime.of(17, 0));
                hours.setIsClosed(false);

                when(providerHoursRepository.findByProviderId(1)).thenReturn(List.of(hours));

                assertTrue(availabilityService.isWithinWorkingHours(1, start, end));
        }

        @Test
        void shouldRejectOutsideWorkingHours() {
                LocalDate date = LocalDate.now().plusDays(2);

                ProviderHours hours = new ProviderHours();
                hours.setProviderId(1);
                hours.setDayOfWeek(date.getDayOfWeek().getValue());
                hours.setStartTime(LocalTime.of(9, 0));
                hours.setEndTime(LocalTime.of(17, 0));
                hours.setIsClosed(false);

                when(providerHoursRepository.findByProviderId(1)).thenReturn(List.of(hours));

                // Starts before opening
                assertFalse(availabilityService.isWithinWorkingHours(1, date.atTime(8, 30), date.atTime(10, 0)));
                // Ends after closing
                assertFalse(availabilityService.isWithinWorkingHours(1, date.atTime(15, 0), date.atTime(17, 30)));
        }

        @Test
        void shouldRejectWorkingHoursWhenClosedOrSpanningDays() {
                LocalDate date = LocalDate.now().plusDays(2);

                ProviderHours closedHours = new ProviderHours();
                closedHours.setProviderId(1);
                closedHours.setDayOfWeek(date.getDayOfWeek().getValue());
                closedHours.setIsClosed(true);

                when(providerHoursRepository.findByProviderId(1)).thenReturn(List.of(closedHours));

                // Closed day
                assertFalse(availabilityService.isWithinWorkingHours(1, date.atTime(10, 0), date.atTime(11, 0)));

                // Spanning midnight
                assertFalse(availabilityService.isWithinWorkingHours(1, date.atTime(23, 0), date.plusDays(1).atTime(1, 0)));
        }

        @Test
        void shouldDetectBlockingAvailabilityWhenServiceIdIsNull() {
                LocalDateTime start = LocalDateTime.now().plusDays(2).withHour(10).withMinute(0);
                LocalDateTime end = start.plusHours(2);

                ProviderAvailability blocking = new ProviderAvailability();
                blocking.setProviderId(1);
                blocking.setServiceId(null); // applies to all services
                blocking.setStartsAt(start.minusMinutes(30));
                blocking.setEndsAt(start.plusMinutes(30));
                blocking.setAvailabilityStatus(AvailabilityStatus.UNAVAILABLE);

                when(providerAvailabilityRepository.findByProviderId(1)).thenReturn(List.of(blocking));

                assertTrue(availabilityService.hasBlockingAvailability(1, 10, start, end));
                assertTrue(availabilityService.hasBlockingAvailability(1, null, start, end));
        }

        @Test
        void shouldRespectServiceSpecificBlockingAvailability() {
                LocalDateTime start = LocalDateTime.now().plusDays(2).withHour(10).withMinute(0);
                LocalDateTime end = start.plusHours(2);

                ProviderAvailability blocking = new ProviderAvailability();
                blocking.setProviderId(1);
                blocking.setServiceId(5); // specific to service 5
                blocking.setStartsAt(start.minusMinutes(30));
                blocking.setEndsAt(start.plusMinutes(30));
                blocking.setAvailabilityStatus(AvailabilityStatus.BLOCKED);

                when(providerAvailabilityRepository.findByProviderId(1)).thenReturn(List.of(blocking));

                // Applies to service 5
                assertTrue(availabilityService.hasBlockingAvailability(1, 5, start, end));
                // Does NOT apply to service 6
                assertFalse(availabilityService.hasBlockingAvailability(1, 6, start, end));
                // Does NOT apply when serviceId is null
                assertFalse(availabilityService.hasBlockingAvailability(1, null, start, end));
        }

        @Test
        void shouldIgnoreNonBlockingOrNonOverlappingAvailability() {
                LocalDateTime start = LocalDateTime.now().plusDays(2).withHour(10).withMinute(0);
                LocalDateTime end = start.plusHours(2);

                // Available record (not blocking)
                ProviderAvailability available = new ProviderAvailability();
                available.setProviderId(1);
                available.setStartsAt(start);
                available.setEndsAt(end);
                available.setAvailabilityStatus(AvailabilityStatus.AVAILABLE);

                // Blocked record but outside window (ends before start)
                ProviderAvailability nonOverlapping = new ProviderAvailability();
                nonOverlapping.setProviderId(1);
                nonOverlapping.setStartsAt(start.minusHours(3));
                nonOverlapping.setEndsAt(start);
                nonOverlapping.setAvailabilityStatus(AvailabilityStatus.BLOCKED);

                when(providerAvailabilityRepository.findByProviderId(1))
                                .thenReturn(List.of(available, nonOverlapping));

                assertFalse(availabilityService.hasBlockingAvailability(1, 1, start, end));
        }
}