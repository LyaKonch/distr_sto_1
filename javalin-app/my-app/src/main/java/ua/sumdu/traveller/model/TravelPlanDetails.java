package ua.sumdu.traveller.model;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

public record TravelPlanDetails(
    @JsonUnwrapped TravelPlan plan,
    List<Location> locations
) {}
