package ua.sumdu.traveller;

import io.javalin.config.JavalinConfig;

public class TravelPlansResources {
    public static void register(JavalinConfig c, TravelPlansService travelPlansService) {
        c.routes.get("/api/travel-plans", travelPlansService::getTravelPlans);
        c.routes.post("/api/travel-plans", travelPlansService::postTravelPlans);
    }
}
