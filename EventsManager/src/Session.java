public class Session {
    private int sessionId;
    private String title;
    private String startTime;
    private String endTime;
    private String speaker;

    public Session(int id, String title, String startTime, String endTime, String speaker) {
        this.sessionId = id;
        this.title = title;
        this.startTime = startTime;
        this.endTime = endTime;
        this.speaker = speaker;
    }

    public int getSessionId() { return sessionId; }
    public String getTitle() { return title; }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }
    public String getSpeaker() { return speaker; }
}