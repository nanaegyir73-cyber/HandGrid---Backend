# HandyGrid API Contracts

> **Owner:** Member 1 (Integration) & Module Owners (Members 6–10)  
> **Status:** Placeholder — align request/response DTOs and status codes with `HandyGrid_Backend_Implementation_Plan.docx`.

## Conventions

- **Base Prefix:** `/api`
- **Response Wrapper:** `ApiResponse<T>` (`success`, `message`, `data`, `errors`)
- **OpenAPI / Swagger UI:** Configured via `OpenApiConfig.java` (Springdoc OpenAPI)
- **WebSocket / STOMP Endpoint:** `/ws` (configured in `WebSocketConfig.java`)

