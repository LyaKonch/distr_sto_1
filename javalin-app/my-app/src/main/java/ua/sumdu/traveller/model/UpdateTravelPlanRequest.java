package ua.sumdu.traveller.model;
import java.math.BigDecimal;
import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonProperty;
public record UpdateTravelPlanRequest(
    String title,
    String description,
    @JsonProperty("start_date") LocalDate startDate,
    @JsonProperty("end_date") LocalDate endDate,
    BigDecimal budget,
    String currency,
    @JsonProperty("is_public") Boolean isPublic,
    Integer version
) {}