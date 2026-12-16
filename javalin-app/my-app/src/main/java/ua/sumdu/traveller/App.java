package ua.sumdu.traveller;
import io.javalin.Javalin;
import java.sql.Connection;

import org.slf4j.LoggerFactory;
import org.slf4j.Logger;

public class App {

    private static final Logger log = LoggerFactory.getLogger(App.class);
    public static void main(String[] args) {
        
        log.info("Starting app");
        var healthService = new HealthService();

        Javalin.create(config -> {
            config.routes.get("/", ctx -> ctx.result("Hello World"));

            HealthResources.register(config, healthService);

        }).start(7070);
    }
}

