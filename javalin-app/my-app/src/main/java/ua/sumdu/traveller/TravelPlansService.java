package ua.sumdu.traveller;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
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
import io.javalin.validation.ValidationException;
import ua.sumdu.traveller.model.CreateTravelPlanRequest;
import ua.sumdu.traveller.model.ErrorResponse;
import ua.sumdu.traveller.model.TravelPlan;
import ua.sumdu.traveller.model.TravelPlanSummary;

public class TravelPlansService {
    
    private static final Logger log = LoggerFactory.getLogger(TravelPlansService.class);

    public void getTravelPlans(Context ctx) {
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
            var msg = e.getMessage() != null ? e.getMessage() : "Unknown error";
            var error = new ErrorResponse("Internal error", List.of(msg), Instant.now().toString());
            ctx.status(HttpStatus.INTERNAL_SERVER_ERROR).json(error);
        }
    }

    public void postTravelPlans(Context ctx) {
        try {
            CreateTravelPlanRequest req = ctx.bodyValidator(CreateTravelPlanRequest.class)
            // Title: must not be blank and max 200 characters
            .check(r -> r.title() != null && !r.title().trim().isEmpty(), "Title must not be empty")
            .check(r -> r.title() == null || r.title().length() <= 200, "Title must be at most 200 characters")
            
            // Dates: end_date must be >= start_date if both are provided
            .check(r -> r.startDate() == null || r.endDate() == null || !r.endDate().isBefore(r.startDate()), 
                "End date must be on or after start date")
            
            // Budget: must be >= 0 if provided
            .check(r -> r.budget() == null || (r.budget().compareTo(BigDecimal.ZERO) >= 0 && r.budget().scale() <= 2), 
                "Budget must be greater than or equal to 0 and has lest than two decimal places")
            
            // Currency: must be a 3-letter code (or null to apply default 'USD')
            .check(r -> r.currency() == null || (r.currency().trim().length() == 3 && r.currency().matches("[A-Z]{3}")), 
                "Currency must be a 3-letter ISO [A-Z]{3} code")
            .get(); // Returns the validated object or throws ValidationException (400)


            // 2. Apply default currency ('USD') if omitted, since passing null in INSERT overrides SQL DEFAULT
            String currency = (req.currency() != null) ? req.currency() : "USD";

            String sql = """
            INSERT INTO travel_plans (title, description, start_date, end_date, budget, currency, is_public)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            RETURNING *
            """;

            try (Connection conn = Database.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, req.title().trim());
                pstmt.setString(2, req.description());
                pstmt.setObject(3, req.startDate());
                pstmt.setObject(4, req.endDate());
                pstmt.setBigDecimal(5, req.budget());
                pstmt.setString(6, currency);
                boolean isPublic = Boolean.TRUE.equals(req.isPublic());
                pstmt.setBoolean(7, isPublic);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        TravelPlan created = new TravelPlan(
                            rs.getObject("id", UUID.class),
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
                        );
                        ctx.status(HttpStatus.CREATED).json(created);
                    }
                }
            }
        } catch(ValidationException e){
            var messages = e.getErrors().values().stream().flatMap(List::stream)
            .map(err -> err.getMessage())
            .toList();
            var valError = new ErrorResponse("Validation error", messages ,Instant.now().toString());
            ctx.status(HttpStatus.BAD_REQUEST).json(valError);
        }catch (Exception e) {
            var msg = e.getMessage() != null ? e.getMessage() : "Unknown error";
        var error = new ErrorResponse("Internal server error", List.of(msg), Instant.now().toString());
            ctx.status(HttpStatus.INTERNAL_SERVER_ERROR).json(error);
        }
    }
    public void getTravelPlanById(Context ctx) {
        
    }

    public void updateTravelPlanById(Context ctx) {
        
    }

    public void deleteTravelPlanById(Context ctx) {
        
    }


}
