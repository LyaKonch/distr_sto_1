package ua.sumdu.traveller;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

import ua.sumdu.traveller.model.Location;
import ua.sumdu.traveller.model.TravelPlan;

public final class Mappers {
    private Mappers() {}  

    public static TravelPlan mapPlan(ResultSet rs) throws SQLException{
        return new TravelPlan(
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
    }
    
    public static Location mapLocation(ResultSet rs) throws SQLException{
        return new Location(
            rs.getObject("id", UUID.class),
            rs.getObject("travel_plan_id", UUID.class),
            rs.getString("name"),
            rs.getString("address"),
            rs.getBigDecimal("latitude"),
            rs.getBigDecimal("longitude"),
            rs.getInt("visit_order"),
            rs.getObject("arrival_date", OffsetDateTime.class),
            rs.getObject("departure_date", OffsetDateTime.class),
            rs.getBigDecimal("budget"),
            rs.getString("notes"),
            rs.getInt("version"),
            rs.getObject("created_at", OffsetDateTime.class)
        );
    }
}