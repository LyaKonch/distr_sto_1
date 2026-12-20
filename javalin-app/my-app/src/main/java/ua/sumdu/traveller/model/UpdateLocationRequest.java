package ua.sumdu.traveller.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record UpdateLocationRequest(
    String name,
    String address,
    BigDecimal latitude,
    BigDecimal longitude,
    @JsonProperty("visit_order") Integer visitOrder,
    @JsonProperty("arrival_date") OffsetDateTime arrivalDate,
    @JsonProperty("departure_date") OffsetDateTime departureDate,
    BigDecimal budget,
    String notes,
    Integer version
) {}