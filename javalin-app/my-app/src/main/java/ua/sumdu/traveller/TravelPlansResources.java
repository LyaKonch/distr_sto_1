package ua.sumdu.traveller;

import io.javalin.config.JavalinConfig;
import static io.javalin.apibuilder.ApiBuilder.*;

public class TravelPlansResources {
    public static void register(JavalinConfig c, TravelPlansService travelPlansService) {
        c.routes.apiBuilder(() -> {
            path("/api/travel-plans", () -> {
                get(travelPlansService::getTravelPlans);
                post(travelPlansService::postTravelPlans);
                path("/{id}", () -> {
                    get(travelPlansService::getTravelPlanById);
                    put(travelPlansService::updateTravelPlanById);
                    delete(travelPlansService::deleteTravelPlanById);
                });
            });
        });
    }
}
