import java.sql.*;

public class DB {
    private static final String URL = "jdbc:sqlite:attendance.db";
    Connection conn;

    public DB() {
        try {
            conn = DriverManager.getConnection(URL);
            conn.createStatement().execute("PRAGMA foreign_keys=ON");
            init();
        } catch (Exception e) { e.printStackTrace(); }
    }

    void init() throws Exception {
        conn.createStatement().execute(
            "CREATE TABLE IF NOT EXISTS sessions(" +
            "id INTEGER PRIMARY KEY AUTOINCREMENT," +
            "subject TEXT," +
            "created_at DATETIME DEFAULT CURRENT_TIMESTAMP," +
            "active INTEGER DEFAULT 1)");
        conn.createStatement().execute(
            "CREATE TABLE IF NOT EXISTS attendance(" +
            "id INTEGER PRIMARY KEY AUTOINCREMENT," +
            "session_id INTEGER," +
            "name TEXT," +
            "roll TEXT," +
            "marked_at DATETIME DEFAULT CURRENT_TIMESTAMP," +
            "UNIQUE(session_id,roll))");
    }

    public int newSession(String subject) {
        try {
            PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO sessions(subject) VALUES(?)",
                Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, subject);
            ps.executeUpdate();
            ResultSet rs = ps.getGeneratedKeys();
            if (rs.next()) return rs.getInt(1);
        } catch (Exception e) { e.printStackTrace(); }
        return -1;
    }

    public boolean mark(int sid, String name, String roll) {
        try {
            PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO attendance(session_id,name,roll) VALUES(?,?,?)");
            ps.setInt(1, sid);
            ps.setString(2, name);
            ps.setString(3, roll);
            ps.executeUpdate();
            return true;
        } catch (Exception e) { return false; }
    }

    public ResultSet getAttendance(int sid) throws Exception {
        PreparedStatement ps = conn.prepareStatement(
            "SELECT name,roll,marked_at FROM attendance WHERE session_id=? ORDER BY marked_at");
        ps.setInt(1, sid);
        return ps.executeQuery();
    }

    public ResultSet getSessions() throws Exception {
        return conn.createStatement().executeQuery(
            "SELECT s.id,s.subject,s.created_at,COUNT(a.id) as cnt " +
            "FROM sessions s LEFT JOIN attendance a ON a.session_id=s.id " +
            "GROUP BY s.id ORDER BY s.created_at DESC");
    }

    public void deactivate(int sid) {
        try { conn.createStatement().execute("UPDATE sessions SET active=0 WHERE id="+sid); }
        catch (Exception e) {}
    }

    public void deleteSession(int sid) {
        try {
            conn.createStatement().execute("DELETE FROM attendance WHERE session_id="+sid);
            conn.createStatement().execute("DELETE FROM sessions WHERE id="+sid);
        } catch (Exception e) {}
    }

    public void deleteRecord(int sid, String roll) {
        try {
            PreparedStatement ps = conn.prepareStatement(
                "DELETE FROM attendance WHERE session_id=? AND roll=?");
            ps.setInt(1, sid); ps.setString(2, roll);
            ps.executeUpdate();
        } catch (Exception e) {}
    }

    public void close() {
        try { if (conn!=null) conn.close(); } catch (Exception e) {}
    }
}
