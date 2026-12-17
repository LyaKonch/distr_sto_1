package ua.sumdu.traveller.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

public record TravelPlanSummary(
    @JsonUnwrapped TravelPlan plan,
    @JsonProperty("location_count") int locationCount
) {}
