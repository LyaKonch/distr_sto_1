package ua.sumdu.traveller;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import ua.sumdu.traveller.model.ErrorResponse;
import ua.sumdu.traveller.model.TravelPlan;
import ua.sumdu.traveller.model.TravelPlanSummary;

public class TravelPlansService {
    private static final Logger log = LoggerFactory.getLogger(TravelPlansService.class);

    public void geTravelPlans(Context ctx) {
        try (Connection conn = Database.getConnection(); Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery("select t.*, (select count(*) from locations l where l.travel_plan_id = t.id) as location_count from travel_plans t");
            List<TravelPlanSummary> plans = new ArrayList<>();
            while(rs.next()){
                plans.add( new TravelPlanSummary(
                    new TravelPlan(rs.getObject("id", UUID.class),
                        rs.getString("title"),
                        rs.getString("description"),
                        rs.getObject("start_date", LocalDate.class),
                        rs.getObject("end_date", LocalDate.class),
                        rs.getBigDecimal("budget"),
                        rs.getString("currency"),
                        rs.getBoolean("is_public"),
                        rs.getInt("version"),
                        rs.getObject("created_at", OffsetDateTime.class),
                        rs.getObject("updated_at", OffsetDateTime.class)
                        ),rs.getInt("location_count")));
            }
            
            ctx.status(HttpStatus.OK).json(plans);
        } catch (Exception e) {
            var error = new ErrorResponse(
                e.getMessage(),
                List.of("Something is wrong"),
                LocalDate.now().toString()
            );
            ctx.status(HttpStatus.SERVICE_UNAVAILABLE).json(error);
        }
    }
}
