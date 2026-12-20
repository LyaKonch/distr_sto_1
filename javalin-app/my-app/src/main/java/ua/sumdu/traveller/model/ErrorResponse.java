package ua.sumdu.traveller.model;

import java.util.List;

public record ErrorResponse(
    String error,
    List<String> details,
    String timestamp
) {};
