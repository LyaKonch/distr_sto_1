package ua.sumdu.traveller;
import io.javalin.Javalin;
import io.javalin.json.JavalinJackson;

import java.sql.Connection;

import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.SerializationFeature;

import org.slf4j.Logger;

public class App {

    private static final Logger log = LoggerFactory.getLogger(App.class);
    public static void main(String[] args) {
        
        log.info("Starting app");
        var healthService = new HealthService();
        var travelPlansService = new TravelPlansService();
        var locationsSerivce = new LocationsService();
        Javalin.create(config -> {
            config.jsonMapper(new JavalinJackson().updateMapper(mapper -> mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)));
            config.routes.get("/", ctx -> ctx.result("Hello World"));

            HealthResources.register(config, healthService);
            TravelPlansResources.register(config, travelPlansService);
            LocationsResources.register(config, locationsSerivce);
        }).start(7070);
    }
}

