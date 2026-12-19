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
import ua.sumdu.traveller.model.ConflictResponse;
import ua.sumdu.traveller.model.CreateLocationRequest;
import ua.sumdu.traveller.model.CreateTravelPlanRequest;
import ua.sumdu.traveller.model.ErrorResponse;
import ua.sumdu.traveller.model.Location;
import ua.sumdu.traveller.model.TravelPlan;
import ua.sumdu.traveller.model.TravelPlanSummary;
import ua.sumdu.traveller.model.UpdateLocationRequest;
import ua.sumdu.traveller.model.UpdateTravelPlanRequest;



public class LocationsService {

    private static final Logger log = LoggerFactory.getLogger(TravelPlansService.class);

    public void postLocationToTravelPlanById(Context ctx) {
        try {
            UUID id = HttpHelpers.parseUUID(ctx);
            if (id == null) return;

            CreateLocationRequest req = ctx.bodyValidator(CreateLocationRequest.class)
                // Name: required, not blank, max 200 chars (matches CHECK (LENGTH(TRIM(name)) > 0))
                .check(r -> r.name() != null && !r.name().trim().isEmpty(), "Name must not be empty")
                .check(r -> r.name() == null || r.name().length() <= 200, "Name must be at most 200 characters")

                // Latitude: between -90 and 90, max 6 decimal places (DECIMAL(10,6))
                .check(r -> r.latitude() == null || 
                    (r.latitude().compareTo(new BigDecimal("-90")) >= 0 && 
                    r.latitude().compareTo(new BigDecimal("90")) <= 0 &&
                    r.latitude().stripTrailingZeros().scale() <= 6),
                    "Latitude must be between -90 and 90 with at most 6 decimal places")

                // Longitude: between -180 and 180, max 6 decimal places (DECIMAL(11,6))
                .check(r -> r.longitude() == null || 
                    (r.longitude().compareTo(new BigDecimal("-180")) >= 0 && 
                    r.longitude().compareTo(new BigDecimal("180")) <= 0 &&
                    r.longitude().stripTrailingZeros().scale() <= 6),
                    "Longitude must be between -180 and 180 with at most 6 decimal places")

                // Dates: departure_date must be >= arrival_date if both are provided
                .check(r -> r.arrivalDate() == null || r.departureDate() == null || 
                    !r.departureDate().isBefore(r.arrivalDate()),
                    "Departure date must be on or after arrival date")

                // Budget: >= 0, max 2 decimal places, fits DECIMAL(10,2) (< 100,000,000)
                .check(r -> r.budget() == null || 
                    (r.budget().compareTo(BigDecimal.ZERO) >= 0 && 
                    r.budget().stripTrailingZeros().scale() <= 2 &&
                    r.budget().compareTo(new BigDecimal("100000000")) < 0),
                    "Budget must be >= 0, have at most 2 decimal places, and be less than 100,000,000")
                .get();

            String sqlInsert = """
                INSERT INTO locations (
                    travel_plan_id,
                    name,
                    address,
                    latitude,
                    longitude,
                    arrival_date,
                    departure_date,
                    budget,
                    notes
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                RETURNING *
                """;
            
            String sqlSelectForUpdate = """
                SELECT id FROM travel_plans WHERE id = ? FOR UPDATE
                """;

            try(Connection conn = Database.getConnection();PreparedStatement stmtForUpdate = conn.prepareStatement(sqlSelectForUpdate)){
                conn.setAutoCommit(false);

                stmtForUpdate.setObject(1, id);

                try(ResultSet rsSelect = stmtForUpdate.executeQuery()){

                    if(rsSelect.next()){
                        try (PreparedStatement stmt = conn.prepareStatement(sqlInsert)) {

                            stmt.setObject(1, id);
                            stmt.setString(2, req.name().trim());
                            stmt.setString(3, req.address());
                            stmt.setBigDecimal(4, req.latitude());
                            stmt.setBigDecimal(5, req.longitude());
                            stmt.setObject(6, req.arrivalDate());
                            stmt.setObject(7, req.departureDate());
                            stmt.setBigDecimal(8, req.budget());
                            stmt.setString(9, req.notes());

                            try (ResultSet rs = stmt.executeQuery()) {
                                if (rs.next()) {
                                    Location createdLocation = Mappers.mapLocation(rs);
                                    conn.commit();
                                    ctx.status(HttpStatus.CREATED).json(createdLocation);
                                }
                            }
                        }
                    }else{
                        conn.rollback();
                        ctx.status(HttpStatus.NOT_FOUND).json(new ErrorResponse(
                            "Travel plan not found", 
                            null, 
                            Instant.now().toString()
                        ));
                    }

                }catch (Exception e) {
                    conn.rollback();
                    throw e;
                }       
            }
        } catch (SQLException e) {
            if ("23514".equals(e.getSQLState())) { // Check constaint violated
                var messages = List.of("Data violates database constraints (e.g. departure_date before arrival_date)");
                var valError = new ErrorResponse("Validation error", messages, Instant.now().toString());
                ctx.status(HttpStatus.BAD_REQUEST).json(valError);
            } else {
                HttpHelpers.internalError(ctx, "create location", e);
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
            HttpHelpers.internalError(ctx, "create location", e);
        }
    }

    public void updateLocationById(Context ctx) {
        try {
            UUID id = HttpHelpers.parseUUID(ctx);
            if (id == null) return;

            UpdateLocationRequest req = ctx.bodyValidator(UpdateLocationRequest.class)
                // Name: якщо передано, не може бути порожнім і не довше 200 символів
                .check(r -> r.name() == null || !r.name().trim().isEmpty(), "Name must not be empty")
                .check(r -> r.name() == null || r.name().length() <= 200, "Name must be at most 200 characters")

                // Latitude: [-90, 90], max 6 decimal places
                .check(r -> r.latitude() == null || 
                    (r.latitude().compareTo(new BigDecimal("-90")) >= 0 && 
                    r.latitude().compareTo(new BigDecimal("90")) <= 0 &&
                    r.latitude().stripTrailingZeros().scale() <= 6),
                    "Latitude must be between -90 and 90 with at most 6 decimal places")

                // Longitude: [-180, 180], max 6 decimal places
                .check(r -> r.longitude() == null || 
                    (r.longitude().compareTo(new BigDecimal("-180")) >= 0 && 
                    r.longitude().compareTo(new BigDecimal("180")) <= 0 &&
                    r.longitude().stripTrailingZeros().scale() <= 6),
                    "Longitude must be between -180 and 180 with at most 6 decimal places")

                // Visit order: > 0 if provided
                .check(r -> r.visitOrder() == null || r.visitOrder() > 0, "Visit order must be greater than 0")

                // Dates: departure_date must be >= arrival_date if both are provided
                .check(r -> r.arrivalDate() == null || r.departureDate() == null || 
                    !r.departureDate().isBefore(r.arrivalDate()),
                    "Departure date must be on or after arrival date")

                // Budget: >= 0, max 2 decimal places
                .check(r -> r.budget() == null || 
                    (r.budget().compareTo(BigDecimal.ZERO) >= 0 && 
                    r.budget().stripTrailingZeros().scale() <= 2 &&
                    r.budget().compareTo(new BigDecimal("100000000")) < 0),
                    "Budget must be greater than or equal to 0 and have at most 2 decimal places")
                .check(r -> r.version() != null && r.version() >= 1, "Version must not be zero")
                .get();

            String sql = """
                UPDATE locations SET
                    name           = COALESCE(?, name),
                    address        = COALESCE(?, address),
                    latitude       = COALESCE(?, latitude),
                    longitude      = COALESCE(?, longitude),
                    visit_order    = COALESCE(?, visit_order),
                    arrival_date   = COALESCE(?, arrival_date),
                    departure_date = COALESCE(?, departure_date),
                    budget         = COALESCE(?, budget),
                    notes          = COALESCE(?, notes),
                    version = version + 1
                WHERE id = ? and version = ?
                RETURNING *
                """;

            try (Connection conn = Database.getConnection(); 
                PreparedStatement stmt = conn.prepareStatement(sql)) {
                
                stmt.setString(1, req.name() != null ? req.name().trim() : null);
                stmt.setString(2, req.address());
                stmt.setBigDecimal(3, req.latitude());
                stmt.setBigDecimal(4, req.longitude());
                stmt.setObject(5, req.visitOrder());
                stmt.setObject(6, req.arrivalDate());
                stmt.setObject(7, req.departureDate());
                stmt.setBigDecimal(8, req.budget());
                stmt.setString(9, req.notes());
                stmt.setObject(10, id);
                stmt.setObject(11, req.version());

                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        Location updatedLocation = Mappers.mapLocation(rs);
                        ctx.status(HttpStatus.OK).json(updatedLocation);
                    } else {
                        String checkSql = "SELECT version FROM locations WHERE id = ?";
                        try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                            checkStmt.setObject(1, id);
                            try (ResultSet checkRs = checkStmt.executeQuery()) {
                                if (checkRs.next()) {
                                    int currentVersion = checkRs.getInt("version");
                                    ctx.status(HttpStatus.CONFLICT).json(new ConflictResponse(
                                        "Conflict: Location was modified by another user",
                                        currentVersion,
                                        "Please refresh and try again"
                                    ));
                                } else {
                                    ctx.status(HttpStatus.NOT_FOUND).json(new ErrorResponse(
                                        "Location not found", 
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
            if ("23514".equals(e.getSQLState())) { // Check constraint violated
                var messages = List.of("Data violates database constraints (e.g. departure_date before arrival_date)");
                var valError = new ErrorResponse("Validation error", messages, Instant.now().toString());
                ctx.status(HttpStatus.BAD_REQUEST).json(valError);
            } else if ("23505".equals(e.getSQLState())) { // Unique constraint violated (travel_plan_id, visit_order)
                ctx.status(HttpStatus.CONFLICT).json(new ConflictResponse(
                    "Conflict: Visit order already exists for this travel plan",
                    null,
                    "Choose a different visit_order"
                ));
            } else {
                HttpHelpers.internalError(ctx, "update location", e);
            }
        } catch (ValidationException e) {
            var messages = e.getErrors().values().stream()
                .flatMap(List::stream)
                .map(err -> err.getMessage())
                .toList();
            var valError = new ErrorResponse("Validation error", messages, Instant.now().toString());
            ctx.status(HttpStatus.BAD_REQUEST).json(valError);
        } catch (Exception e) {
            HttpHelpers.internalError(ctx, "update location", e);
        }
    }


    public void deleteLocationById(Context ctx) {
        try{
            UUID id = HttpHelpers.parseUUID(ctx);
            if (id == null) return;

            String sql = "DELETE FROM locations WHERE id = ?";
            try (Connection conn = Database.getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setObject(1, id);
                int rowsAffected = stmt.executeUpdate();
                if(rowsAffected == 0){
                    ctx.status(HttpStatus.NOT_FOUND).json(new ErrorResponse("Location not found", null, Instant.now().toString()));
                    return;
                }

                ctx.status(HttpStatus.NO_CONTENT);
            }       
        }catch (Exception e) {
            HttpHelpers.internalError(ctx, "delete location", e);
        }
    }    
    
}
