package ua.sumdu.traveller;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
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
import ua.sumdu.traveller.model.Location;
import ua.sumdu.traveller.model.TravelPlan;
import ua.sumdu.traveller.model.TravelPlanDetails;
import ua.sumdu.traveller.model.TravelPlanSummary;
import ua.sumdu.traveller.model.UpdateTravelPlanRequest;
import ua.sumdu.traveller.model.ConflictResponse;

public class TravelPlansService {

    private static final Logger log = LoggerFactory.getLogger(TravelPlansService.class);

    public void getTravelPlans(Context ctx) {
        try (Connection conn = Database.getConnection(); Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery("select t.*, (select count(*) from locations l where l.travel_plan_id = t.id) as location_count from travel_plans t order by t.updated_at desc");
            List<TravelPlanSummary> plans = new ArrayList<>();
            while(rs.next()){
                plans.add( new TravelPlanSummary(
                    Mappers.mapPlan(rs),
                    rs.getInt("location_count")
                ));
            }
            
            ctx.status(HttpStatus.OK).json(plans);
        } catch (Exception e) {
            HttpHelpers.internalError(ctx, "list travel plans", e);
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
                        TravelPlan created = Mappers.mapPlan(rs);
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
            HttpHelpers.internalError(ctx, "create travel plan", e);
        }
    }

    public void getTravelPlanById(Context ctx) {
        try{
            UUID id = HttpHelpers.parseUUID( ctx);
            if (id == null) return;

            String sql = "SELECT * FROM travel_plans WHERE id = ?";
            try (Connection conn = Database.getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setObject(1, id);
                
                try(ResultSet rs = stmt.executeQuery()){
                    if(rs.next()){
                        TravelPlan trvPlan = Mappers.mapPlan(rs);
                        
                        List<Location> locations = new ArrayList<>();
                        try(PreparedStatement locStmt = conn.prepareStatement("SELECT * FROM locations WHERE travel_plan_id = ? ORDER BY visit_order")){
                            locStmt.setObject(1, id);
                            try (ResultSet locRs = locStmt.executeQuery();) {
                            while (locRs.next()) {
                                locations.add(Mappers.mapLocation(locRs));
                            }
                         }
                        }
                        
                        TravelPlanDetails travelPlanDetails = new TravelPlanDetails(trvPlan, locations);
                        ctx.status(HttpStatus.OK).json(travelPlanDetails);

                    }else{
                        ctx.status(HttpStatus.NOT_FOUND).json(new ErrorResponse("Travel plan not found", null, Instant.now().toString()));
                    }
                }
                
                
            } 
        }catch (Exception e) {
            HttpHelpers.internalError(ctx, "get travel plan", e);
        }
    }

    public void updateTravelPlanById(Context ctx) {
        try {
            UUID id = HttpHelpers.parseUUID(ctx);
            if (id == null) return;

            UpdateTravelPlanRequest req = ctx.bodyValidator(UpdateTravelPlanRequest.class)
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
                .check(r -> r.version() != null && r.version() >= 1, "Version must not be zero")
                .get();

            String sql = """
                UPDATE travel_plans SET
                    title       = ?,
                    description = COALESCE(?, description),
                    start_date  = COALESCE(?, start_date),
                    end_date    = COALESCE(?, end_date),
                    budget      = COALESCE(?, budget),
                    currency    = COALESCE(?, currency),
                    is_public   = COALESCE(?, is_public),
                    version     = version + 1
                WHERE id = ? AND version = ?
                RETURNING *
                """;

            try (Connection conn = Database.getConnection(); 
                PreparedStatement stmt = conn.prepareStatement(sql)) {
                
                stmt.setString(1, req.title().trim());
                stmt.setString(2, req.description());
                stmt.setObject(3, req.startDate());
                stmt.setObject(4, req.endDate());
                stmt.setBigDecimal(5, req.budget());
                stmt.setString(6, req.currency());
                stmt.setObject(7, req.isPublic());
                stmt.setObject(8, id);
                stmt.setInt(9, req.version());

                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        TravelPlan updatedPlan = Mappers.mapPlan(rs);
                        ctx.status(HttpStatus.OK).json(updatedPlan);
                    } else {
                        // Перевіряємо, чи існує взагалі запис, чи просто не зійшлася версія
                        String checkSql = "SELECT version FROM travel_plans WHERE id = ?";
                        try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                            checkStmt.setObject(1, id);
                            try (ResultSet checkRs = checkStmt.executeQuery()) {
                                if (checkRs.next()) {
                                    int currentVersion = checkRs.getInt("version");
                                    ctx.status(HttpStatus.CONFLICT).json(new ConflictResponse(
                                        "Conflict: Travel plan was modified by another user",
                                        currentVersion,
                                        "Please refresh and try again"
                                    ));
                                } else {
                                    ctx.status(HttpStatus.NOT_FOUND).json(new ErrorResponse(
                                        "Travel plan not found", 
                                        null, 
                                        Instant.now().toString()
                                    ));
                                }
                            }
                        }
                    }
                }
            }
        } catch (SQLException e) {
            if ("23514".equals(e.getSQLState())) { // Check constaint violated
                var messages = List.of("Data violates database constraints (e.g. end_date before start_date)");
                var valError = new ErrorResponse("Validation error", messages, Instant.now().toString());
                ctx.status(HttpStatus.BAD_REQUEST).json(valError);
            } else {
                HttpHelpers.internalError(ctx, "update travel plan", e);
            }
        } 
        catch (ValidationException e) {
            var messages = e.getErrors().values().stream()
                .flatMap(List::stream)
                .map(err -> err.getMessage())
                .toList();
            var valError = new ErrorResponse("Validation error", messages, Instant.now().toString());
            ctx.status(HttpStatus.BAD_REQUEST).json(valError);
        } catch (Exception e) {
            HttpHelpers.internalError(ctx, "update travel plan", e);
        }
    }


    public void deleteTravelPlanById(Context ctx) {
        try{
            UUID id = HttpHelpers.parseUUID(ctx);
            if (id == null) return;

            String sql = "DELETE FROM travel_plans WHERE id = ?";
            try (Connection conn = Database.getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setObject(1, id);
                int rowsAffected = stmt.executeUpdate();
                if(rowsAffected == 0){
                    ctx.status(HttpStatus.NOT_FOUND).json(new ErrorResponse("Travel plan not found", null, Instant.now().toString()));
                    return;
                }

                ctx.status(HttpStatus.NO_CONTENT);
            }       
        }catch (Exception e) {
            HttpHelpers.internalError(ctx, "delete travel plan", e);
        }
    }

}
