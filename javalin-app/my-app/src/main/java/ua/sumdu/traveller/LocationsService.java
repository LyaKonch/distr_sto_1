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



public class LocationsService {

    private static final Logger log = LoggerFactory.getLogger(TravelPlansService.class);

    public void postLocationToTravelPlanById(Context ctx) {
        
    }

    public void updateLocationToTravelPlanById(Context ctx) {
        
    }

    public void deleteLocationToTravelPlanById(Context ctx) {
        
    }    
    
}
