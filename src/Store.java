import java.util.*;

public class Store {
    public static volatile boolean active = false;
    public static final List<String[]> records = Collections.synchronizedList(new ArrayList<>());
    // String[3]: [name, roll, time]

    public static void clear() { records.clear(); }

    public static void add(String name, String roll) {
        String t = new java.text.SimpleDateFormat("HH:mm:ss").format(new Date());
        records.add(new String[]{name, roll, t});
    }

    public static boolean hasRoll(String roll) {
        synchronized(records) {
            for (String[] r : records)
                if (r[1].equalsIgnoreCase(roll.trim())) return true;
        }
        return false;
    }

    public static void removeRoll(String roll) {
        synchronized(records) {
            records.removeIf(r -> r[1].equalsIgnoreCase(roll.trim()));
        }
    }

    public static List<String[]> snapshot() {
        synchronized(records) { return new ArrayList<>(records); }
    }
}
