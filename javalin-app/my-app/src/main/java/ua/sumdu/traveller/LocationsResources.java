package ua.sumdu.traveller;

import io.javalin.config.JavalinConfig;
import static io.javalin.apibuilder.ApiBuilder.*;

public class LocationsResources {
    public static void register(JavalinConfig c, LocationsService locationsService) {
        c.routes.apiBuilder(() -> {
            path("/api", () -> {
                path("/travel-plans", () -> {
                    path("/{id}", () -> {
                        path("/locations", () -> {
                            post(locationsService::postLocationToTravelPlanById);
                        });
                    });
                });
                path("/locations/{id}",()->{
                    put(locationsService::updateLocationToTravelPlanById);
                    delete(locationsService::deleteLocationToTravelPlanById);
                });
            });
        });
    }
}
