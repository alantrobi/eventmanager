import java.util.ArrayList;
import java.util.List;

public class Event {
    private int eventId;
    private String title;
    private String date;
    private int seatLimit;
    private List<Session> sessions;
    private int registrationCount;

    public Event(int id, String title, String date, int seatLimit) {
        this.eventId = id;
        this.title = title;
        this.date = date;
        this.seatLimit = seatLimit;
        this.sessions = new ArrayList<>();
    }
    
    // Add this setter method
    public void setRegistrationCount(int count) {
        this.registrationCount = count;
    }

    // Existing getters and setters...
    public int getEventId() { return eventId; }
    public String getTitle() { return title; }
    public String getDate() { return date; }
    public int getSeatLimit() { return seatLimit; }
    public List<Session> getSessions() { return sessions; }
    public void setSessions(List<Session> sessions) { this.sessions = sessions; }
}