package ua.sumdu.traveller;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import ua.sumdu.traveller.model.DatabaseHealth;
import ua.sumdu.traveller.model.HealthCheck;

import java.sql.Connection;
import java.sql.Statement;
import java.time.Instant;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HealthService {

  private static final Logger log = LoggerFactory.getLogger(HealthService.class);

  public void getHealth(Context ctx) {
    try (Connection conn = Database.getConnection(); Statement stmt = conn.createStatement()) {
      if (conn.isValid(3)) {
        long start = System.currentTimeMillis();
        stmt.execute("SELECT 1");
        long dbTime = System.currentTimeMillis() - start;

        var db = new DatabaseHealth("healthy", dbTime);
        var health = new HealthCheck("healthy", Instant.now().toString(), 0, db);
        ctx.status(HttpStatus.OK).json(health);
      } else {
        log.warn("Health check failed: connection is invalid");
        var db = new DatabaseHealth("unhealthy", 0);
        var health = new HealthCheck("unhealthy", Instant.now().toString(), 0, db);
        ctx.status(HttpStatus.SERVICE_UNAVAILABLE).json(health);
      }
    } catch (Exception e) {
      log.warn("Health check failed", e);
        var db = new DatabaseHealth("unhealthy", 0);
        var health = new HealthCheck("unhealthy", Instant.now().toString(), 0, db);
        ctx.status(HttpStatus.SERVICE_UNAVAILABLE).json(health);
    }
  }
}