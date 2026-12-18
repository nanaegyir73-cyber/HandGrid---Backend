package com.handygrid.service.dto;

import com.handygrid.service.ServiceStatus;
import jakarta.validation.constraints.NotNull;

public record ServiceStatusRequest(@NotNull ServiceStatus status) {
}
