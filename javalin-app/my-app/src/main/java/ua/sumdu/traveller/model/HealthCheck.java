package ua.sumdu.traveller.model;

public record HealthCheck(String status, String timestamp, long uptime, DatabaseHealth database) {}
