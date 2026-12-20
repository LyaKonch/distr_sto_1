package ua.sumdu.traveller.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

public record Location(
    UUID id,
    @JsonProperty("travel_plan_id") UUID travelPlanId,
    String name,
    String address,
    BigDecimal latitude,
    BigDecimal longitude,
    @JsonProperty("visit_order") int visitOrder,
    @JsonProperty("arrival_date") OffsetDateTime arrivalDate,
    @JsonProperty("departure_date") OffsetDateTime departureDate,
    BigDecimal budget,
    String notes,
    int version,
    @JsonProperty("created_at") OffsetDateTime createdAt
) {}
