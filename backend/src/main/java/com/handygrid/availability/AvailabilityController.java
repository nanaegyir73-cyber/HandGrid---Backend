package com.handygrid.availability;


public class AvailabilityController {
    package com.handygrid.availability;

import com.handygrid.availability.entity.ProviderHours;
import com.handygrid.availability.entity.ProviderAvailability;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/availability")
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    public AvailabilityController(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    // Get a provider's working hours
    @GetMapping("/hours/{providerId}")
    public List<ProviderHours> getProviderHours(
            @PathVariable Integer providerId) {

        return availabilityService.getProviderHours(providerId);
    }

    // Save or update working hours
    @PostMapping("/hours")
    public ProviderHours saveProviderHours(
            @RequestBody ProviderHours hours) {

        return availabilityService.saveProviderHours(hours);
    }

    // Get a provider's availability records
    @GetMapping("/{providerId}")
    public List<ProviderAvailability> getProviderAvailability(
            @PathVariable Integer providerId) {

        return availabilityService.getProviderAvailability(providerId);
    }

    // Create an availability record
    @PostMapping
    public ProviderAvailability saveAvailability(
            @RequestBody ProviderAvailability availability) {

        return availabilityService.saveAvailability(availability);
    }
}
}
