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

    @GetMapping("/hours/{providerId}")
    public List<ProviderHours> getProviderHours(
            @PathVariable Integer providerId) {
        return availabilityService.getProviderHours(providerId);
    }

    @PostMapping("/hours")
    public ProviderHours saveProviderHours(
            @RequestBody ProviderHours hours) {
        return availabilityService.saveProviderHours(hours);
    }

    @GetMapping("/{providerId}")
    public List<ProviderAvailability> getProviderAvailability(
            @PathVariable Integer providerId) {
        return availabilityService.getProviderAvailability(providerId);
    }

    @PostMapping
    public ProviderAvailability saveAvailability(
            @RequestBody ProviderAvailability availability) {
        return availabilityService.saveAvailability(availability);
    }
}