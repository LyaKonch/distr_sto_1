package ua.sumdu.traveller.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ConflictResponse(
    String error,
    @JsonProperty("current_version") Integer currentVersion,
    String message
) {}
