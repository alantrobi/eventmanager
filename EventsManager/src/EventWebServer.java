import static spark.Spark.*;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.sql.SQLException;
import java.util.Map;

public class EventWebServer {
    public static void main(String[] args) {
        DatabaseManager.initializeDatabase();
        port(4567);
        staticFiles.externalLocation("public");
        Gson gson = new GsonBuilder().serializeNulls().create();

        // --- Passcode API ---
        get("/api/hasPasscode", (req, res) -> {
            res.type("application/json");
            return gson.toJson(Map.of("hasPasscode", DatabaseManager.hasPasscode()));
        });
        post("/api/setPasscode", (req, res) -> {
            DatabaseManager.setPasscodeHash(SecurityManager.hashPasscode(req.queryParams("passcode")));
            return "{\"ok\":true}";
        });
        post("/api/verifyPasscode", (req, res) -> {
            boolean verified = SecurityManager.verifyPasscode(req.queryParams("passcode"), DatabaseManager.getPasscodeHash());
            return "{\"verified\":" + verified + "}";
        });

        // --- Public & Admin Event API ---
        get("/api/events", (req, res) -> {
            res.type("application/json");
            return gson.toJson(DatabaseManager.getActiveEvents());
        });
        post("/api/events", (req, res) -> {
            int newId = DatabaseManager.createEvent(req.queryParams("name"), req.queryParams("date"), Integer.parseInt(req.queryParams("max")));
            return "{\"id\":" + newId + "}";
        });
        post("/api/event/:id/cancel", (req, res) -> {
            boolean ok = DatabaseManager.cancelEvent(Integer.parseInt(req.params("id")));
            return "{\"ok\":" + ok + "}";
        });
        put("/api/event/:id", (req, res) -> {
            boolean ok = DatabaseManager.updateEventDate(Integer.parseInt(req.params("id")), req.queryParams("date"));
            return "{\"ok\":" + ok + "}";
        });
        post("/api/events/cleanup", (req, res) -> {
            int deletedCount = DatabaseManager.deleteCancelledEvents();
            return "{\"deleted\":" + deletedCount + "}";
        });
        post("/api/event/:id/sessions", (req, res) -> {
            int sessionId = DatabaseManager.addSessionToEvent(Integer.parseInt(req.params("id")), req.queryParams("title"), req.queryParams("startTime"), req.queryParams("endTime"), req.queryParams("speaker"));
            return "{\"id\":" + sessionId + "}";
        });

        post("/api/event/:id/participant", (req, res) -> {
            res.type("application/json");
            int eventId = Integer.parseInt(req.params("id"));
            Event event = DatabaseManager.getEventById(eventId);
            if (event != null && DatabaseManager.getRegistrationCount(eventId) >= event.getSeatLimit()) {
                res.status(409); // Conflict
                return "{\"error\":\"Event is full\"}";
            }
            try {
                int regId = DatabaseManager.registerParticipantForEvent(eventId, req.queryParams("name"), req.queryParams("email"), req.queryParams("collegeId"), "");
                return "{\"id\":" + regId + "}";
            } catch (SQLException e) {
                if (e.getMessage().contains("already registered")) {
                    res.status(409); // Conflict
                    return "{\"error\":\"You are already registered for this event.\"}";
                }
                e.printStackTrace(); // Log other errors for debugging
                res.status(500);
                return "{\"error\":\"Database error during registration.\"}";
            }
        });

        get("/api/event/:id/participants", (req, res) -> {
            res.type("application/json");
            return gson.toJson(DatabaseManager.getParticipantsByEvent(Integer.parseInt(req.params("id"))));
        });
        delete("/api/participant/:id", (req, res) -> {
            boolean ok = DatabaseManager.deleteParticipant(Integer.parseInt(req.params("id")));
            return "{\"ok\":" + ok + "}";
        });
        put("/api/participant/:id", (req, res) -> {
            boolean ok = DatabaseManager.updateParticipant(Integer.parseInt(req.params("id")), req.queryParams("name"), req.queryParams("email"), req.queryParams("collegeId"));
            return "{\"ok\":" + ok + "}";
        });
    }
}