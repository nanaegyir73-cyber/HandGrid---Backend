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
}