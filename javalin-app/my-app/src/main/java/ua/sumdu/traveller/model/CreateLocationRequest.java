package ua.sumdu.traveller.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CreateLocationRequest(
    String name,
    String address,
    BigDecimal latitude,
    BigDecimal longitude,
    @JsonProperty("arrival_date") OffsetDateTime arrivalDate,
    @JsonProperty("departure_date") OffsetDateTime departureDate,
    BigDecimal budget,
    String notes
) {}
