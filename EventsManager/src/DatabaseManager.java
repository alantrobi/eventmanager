import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import org.sqlite.SQLiteConfig;

public class DatabaseManager {
    private static final String DB_URL = "jdbc:sqlite:eventManager.db";

    public static Connection getConnection() throws SQLException {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        return DriverManager.getConnection(DB_URL, config.toProperties());
    }

    public static void initializeDatabase() {
    try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS settings (id INTEGER PRIMARY KEY CHECK (id = 1), passcode_hash TEXT);");
            stmt.execute("INSERT OR IGNORE INTO settings(id) VALUES(1);");
            stmt.execute("CREATE TABLE IF NOT EXISTS users (id INTEGER PRIMARY KEY, name TEXT NOT NULL, email TEXT UNIQUE NOT NULL);");
            stmt.execute("CREATE TABLE IF NOT EXISTS participants (user_id INTEGER UNIQUE, college_id TEXT, department TEXT, FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE);");
            stmt.execute("CREATE TABLE IF NOT EXISTS events (id INTEGER PRIMARY KEY, title TEXT NOT NULL, date TEXT, seat_limit INTEGER, is_cancelled INTEGER DEFAULT 0);");
            stmt.execute("CREATE TABLE IF NOT EXISTS sessions (id INTEGER PRIMARY KEY, event_id INTEGER NOT NULL, title TEXT NOT NULL, start_time TEXT, end_time TEXT, speaker TEXT, FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE);");
            stmt.execute("CREATE TABLE IF NOT EXISTS registrations (id INTEGER PRIMARY KEY, event_id INTEGER NOT NULL, participant_user_id INTEGER NOT NULL, FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE, FOREIGN KEY (participant_user_id) REFERENCES users(id) ON DELETE CASCADE, UNIQUE(event_id, participant_user_id));");
            System.out.println("Feature-complete database initialized.");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // --- Passcode Methods ---
    public static String getPasscodeHash() {
        String sql = "SELECT passcode_hash FROM settings WHERE id = 1";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getString(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public static void setPasscodeHash(String hash) {
        String sql = "UPDATE settings SET passcode_hash = ? WHERE id = 1";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hash);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static boolean hasPasscode() {
        String hash = getPasscodeHash();
        return hash != null && !hash.isEmpty();
    }

    // --- Event & Session Methods ---
    public static List<Event> getActiveEvents() {
        List<Event> list = new ArrayList<>();
        String sql = "SELECT * FROM events WHERE is_cancelled = 0";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Event event = new Event(rs.getInt("id"), rs.getString("title"), rs.getString("date"), rs.getInt("seat_limit"));
                event.setSessions(getSessionsByEvent(event.getEventId()));
                event.setRegistrationCount(getRegistrationCount(event.getEventId())); // Add this line
                list.add(event);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public static Event getEventById(int eventId) {
        String sql = "SELECT * FROM events WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return new Event(rs.getInt("id"), rs.getString("title"), rs.getString("date"), rs.getInt("seat_limit"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public static int createEvent(String title, String date, int seatLimit) {
        String sql = "INSERT INTO events(title, date, seat_limit) VALUES(?,?,?)";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, title);
            ps.setString(2, date);
            ps.setInt(3, seatLimit);
            ps.executeUpdate();
            ResultSet gk = ps.getGeneratedKeys();
            if (gk.next()) {
                return gk.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    public static boolean cancelEvent(int eventId) {
        String sql = "UPDATE events SET is_cancelled = 1 WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public static boolean updateEventDate(int eventId, String newDate) {
        String sql = "UPDATE events SET date = ? WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newDate);
            ps.setInt(2, eventId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public static int deleteCancelledEvents() {
        String sql = "DELETE FROM events WHERE is_cancelled = 1";
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try (Statement stmt = conn.createStatement()) {
                int deletedRows = stmt.executeUpdate(sql);
                conn.commit();
                return deletedRows;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public static List<Session> getSessionsByEvent(int eventId) {
        List<Session> list = new ArrayList<>();
        String sql = "SELECT * FROM sessions WHERE event_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Session(rs.getInt("id"), rs.getString("title"), rs.getString("start_time"), rs.getString("end_time"), rs.getString("speaker")));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public static int addSessionToEvent(int eventId, String title, String startTime, String endTime, String speaker) {
        String sql = "INSERT INTO sessions(event_id, title, start_time, end_time, speaker) VALUES(?,?,?,?,?)";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, eventId);
            ps.setString(2, title);
            ps.setString(3, startTime);
            ps.setString(4, endTime);
            ps.setString(5, speaker);
            ps.executeUpdate();
            ResultSet gk = ps.getGeneratedKeys();
            if (gk.next()) {
                return gk.getInt(1);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return -1;
    }

    // --- Participant & Registration Methods ---
    public static int getRegistrationCount(int eventId) {
        String sql = "SELECT COUNT(*) FROM registrations WHERE event_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public static List<Participant> getParticipantsByEvent(int eventId) {
        List<Participant> list = new ArrayList<>();
        String sql = "SELECT u.id, u.name, u.email, p.college_id, p.department FROM users u JOIN participants p ON u.id = p.user_id JOIN registrations r ON u.id = r.participant_user_id WHERE r.event_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Participant(rs.getInt("id"), rs.getString("name"), rs.getString("email"), rs.getString("college_id"), rs.getString("department")));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public static boolean deleteParticipant(int userId) {
        String sql = "DELETE FROM users WHERE id = ?"; // ON DELETE CASCADE will handle the rest
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public static boolean updateParticipant(int userId, String name, String email, String collegeId) {
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement psUser = conn.prepareStatement("UPDATE users SET name = ?, email = ? WHERE id = ?");
                 PreparedStatement psPart = conn.prepareStatement("UPDATE participants SET college_id = ? WHERE user_id = ?")) {
                
                psUser.setString(1, name);
                psUser.setString(2, email);
                psUser.setInt(3, userId);
                psUser.executeUpdate();

                psPart.setString(1, collegeId);
                psPart.setInt(2, userId);
                psPart.executeUpdate();

                conn.commit();
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return false;
    }

    public static int registerParticipantForEvent(int eventId, String name, String email, String collegeId, String department) throws SQLException {
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            int userId = -1;

            // Step 1: Find user by email.
            try (PreparedStatement psFind = conn.prepareStatement("SELECT id FROM users WHERE email = ?")) {
                psFind.setString(1, email);
                ResultSet rs = psFind.executeQuery();
                if (rs.next()) {
                    userId = rs.getInt(1);
                }
            }

            // Step 2: If user doesn't exist, create them.
            if (userId == -1) {
                try (PreparedStatement psCreate = conn.prepareStatement("INSERT INTO users(name, email) VALUES(?,?)", Statement.RETURN_GENERATED_KEYS)) {
                    psCreate.setString(1, name);
                    psCreate.setString(2, email);
                    psCreate.executeUpdate();
                    ResultSet gk = psCreate.getGeneratedKeys();
                    if (gk.next()) {
                        userId = gk.getInt(1);
                    }
                }
            }

            if (userId == -1) {
                conn.rollback();
                return -1; // Failed to create or find user
            }

            // Step 3: Insert or Update participant details (college ID, etc.).
            String upsertSQL = "INSERT INTO participants(user_id, college_id, department) VALUES(?,?,?) ON CONFLICT(user_id) DO UPDATE SET college_id=excluded.college_id, department=excluded.department";
            try (PreparedStatement psUpsert = conn.prepareStatement(upsertSQL)) {
                psUpsert.setInt(1, userId);
                psUpsert.setString(2, collegeId);
                psUpsert.setString(3, department);
                psUpsert.executeUpdate();
            }

            // Step 4: Insert the new registration. The UNIQUE constraint will cause an exception if it's a duplicate.
            try (PreparedStatement psRegister = conn.prepareStatement("INSERT INTO registrations(event_id, participant_user_id) VALUES(?,?)", Statement.RETURN_GENERATED_KEYS)) {
                psRegister.setInt(1, eventId);
                psRegister.setInt(2, userId);
                psRegister.executeUpdate();
                ResultSet gk = psRegister.getGeneratedKeys();
                if (gk.next()) {
                    conn.commit();
                    return gk.getInt(1);
                }
            }

            conn.rollback();
            return -1;
        } catch (SQLException ex) {
            // If the error is due to the UNIQUE constraint, provide a specific message.
            if (ex.getMessage().contains("UNIQUE constraint failed")) {
                throw new SQLException("Participant is already registered for this event.", ex);
            }
            throw ex; // Re-throw other errors
        }
    }
}