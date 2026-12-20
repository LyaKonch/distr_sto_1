package ua.sumdu.traveller;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import ua.sumdu.traveller.model.ErrorResponse;

public final class HttpHelpers {
    private static final Logger log = LoggerFactory.getLogger(HttpHelpers.class);
    private HttpHelpers() {}

    public static UUID parseUUID(Context ctx){
        try{
            UUID id = UUID.fromString(ctx.pathParam("id"));
            return id;
        }catch(IllegalArgumentException e ){
            var message = e.getMessage() != null ? List.of(e.getMessage()) : List.of("Provided id is not UUID format");
            var valError = new ErrorResponse("Invalid id", message ,Instant.now().toString());
            ctx.status(HttpStatus.BAD_REQUEST).json(valError);
            return null; 
        } 
    }

    public static void internalError(Context ctx, String action, Exception e) {
        log.error("Failed to {}", action, e);
        ctx.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .json(new ErrorResponse("Internal server error", null, Instant.now().toString()));
    }
}