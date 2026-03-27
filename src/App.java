import java.awt.*;
import java.awt.event.*;
import java.net.*;
import java.sql.*;
import java.util.*;

public class App extends Frame {
    DB db;
    Server server;
    QR qr;

    Label lblSubject, lblUrl, lblTimer, lblCount, lblStatus;
    java.awt.List liveList, histList;
    Button btnNew, btnStop, btnDelSession, btnDelStudent;
    TextField tfIP;           // editable IP field

    ArrayList<String> rollIndex = new ArrayList<>();
    volatile boolean active = false;
    volatile int seconds = 0;
    volatile int currentSid = -1;
    volatile int lastCount = -1;

    Thread timerThread, refreshThread;

    public App() {
        db = new DB();
        setTitle("Smart Attendance — QR");
        setSize(1000, 660);
        setLayout(new BorderLayout());
        setBackground(new Color(245,245,248));

        buildTop();
        buildLeft();
        buildCenter();
        buildStatus();
        loadHistory();

        addWindowListener(new WindowAdapter(){
            public void windowClosing(WindowEvent e){
                active = false;
                Store.active = false;
                if (server!=null) server.stop();
                db.close();
                System.exit(0);
            }
        });
        setLocationRelativeTo(null);
        setVisible(true);
    }

    void buildTop() {
        Panel p = new Panel(new BorderLayout());
        p.setBackground(new Color(25,25,55));
        p.setPreferredSize(new Dimension(0,52));

        Label t = new Label("  Smart Attendance System");
        t.setFont(new Font("SansSerif",Font.BOLD,16));
        t.setForeground(Color.WHITE);

        // IP row — auto-detected but editable
        Panel ipRow = new Panel(new FlowLayout(FlowLayout.RIGHT,6,10));
        ipRow.setBackground(new Color(25,25,55));
        Label ipLbl = new Label("Your IP:");
        ipLbl.setForeground(new Color(180,180,220));
        ipLbl.setFont(new Font("SansSerif",Font.PLAIN,12));
        tfIP = new TextField(getIP(), 14);
        tfIP.setFont(new Font("Monospaced",Font.PLAIN,12));

        btnNew  = new Button("+ New Session");
        btnStop = new Button("Stop Session");
        btnNew.setFont(new Font("SansSerif",Font.BOLD,13));
        btnStop.setFont(new Font("SansSerif",Font.BOLD,13));
        btnStop.setEnabled(false);
        btnNew.addActionListener(e -> askSubject());
        btnStop.addActionListener(e -> stopSession());

        ipRow.add(ipLbl); ipRow.add(tfIP);
        ipRow.add(new Label("  "));
        ipRow.add(btnNew); ipRow.add(btnStop);

        p.add(t, BorderLayout.CENTER);
        p.add(ipRow, BorderLayout.EAST);
        add(p, BorderLayout.NORTH);
    }

    void buildLeft() {
        Panel p = new Panel(new BorderLayout(0,4));
        p.setBackground(new Color(220,220,232));
        p.setPreferredSize(new Dimension(205,0));

        Label l = new Label("  Past Sessions");
        l.setFont(new Font("SansSerif",Font.BOLD,13));
        l.setBackground(new Color(45,45,85));
        l.setForeground(Color.WHITE);
        l.setPreferredSize(new Dimension(0,32));

        histList = new java.awt.List();
        histList.setFont(new Font("SansSerif",Font.PLAIN,12));
        histList.addItemListener(e -> showHistory());

        btnDelSession = new Button("Delete Session");
        btnDelSession.setFont(new Font("SansSerif",Font.PLAIN,12));
        btnDelSession.addActionListener(e -> deleteSession());

        p.add(l, BorderLayout.NORTH);
        p.add(histList, BorderLayout.CENTER);
        p.add(btnDelSession, BorderLayout.SOUTH);
        add(p, BorderLayout.WEST);
    }

    void buildCenter() {
        Panel c = new Panel(new BorderLayout(10,0));
        c.setBackground(new Color(245,245,248));

        // QR side
        Panel qside = new Panel(new BorderLayout(0,6));
        qside.setBackground(new Color(245,245,248));
        qside.setPreferredSize(new Dimension(310,0));

        qr = new QR();
        qr.setBackground(Color.WHITE);
        qr.setPreferredSize(new Dimension(290,290));

        lblSubject = new Label("No active session", Label.CENTER);
        lblSubject.setFont(new Font("SansSerif",Font.BOLD,13));

        lblUrl = new Label("Start a session to generate QR", Label.CENTER);
        lblUrl.setFont(new Font("Monospaced",Font.PLAIN,10));

        lblTimer = new Label("", Label.CENTER);
        lblTimer.setFont(new Font("SansSerif",Font.BOLD,22));

        Panel info = new Panel(new GridLayout(3,1,2,2));
        info.setBackground(new Color(245,245,248));
        info.add(lblSubject); info.add(lblUrl); info.add(lblTimer);

        qside.add(qr, BorderLayout.CENTER);
        qside.add(info, BorderLayout.SOUTH);

        // Live log side
        Panel rside = new Panel(new BorderLayout(0,0));
        rside.setBackground(new Color(245,245,248));

        Panel hdr = new Panel(new FlowLayout(FlowLayout.LEFT,12,6));
        hdr.setBackground(new Color(45,45,85));
        Label lt = new Label("Live Attendance Log");
        lt.setFont(new Font("SansSerif",Font.BOLD,13));
        lt.setForeground(Color.WHITE);
        lblCount = new Label("0 present");
        lblCount.setFont(new Font("SansSerif",Font.PLAIN,12));
        lblCount.setForeground(Color.WHITE);
        hdr.add(lt); hdr.add(lblCount);

        liveList = new java.awt.List();
        liveList.setFont(new Font("Monospaced",Font.PLAIN,13));

        btnDelStudent = new Button("Remove Selected Student");
        btnDelStudent.setFont(new Font("SansSerif",Font.PLAIN,12));
        btnDelStudent.addActionListener(e -> deleteStudent());

        rside.add(hdr, BorderLayout.NORTH);
        rside.add(liveList, BorderLayout.CENTER);
        rside.add(btnDelStudent, BorderLayout.SOUTH);

        c.add(qside, BorderLayout.WEST);
        c.add(rside, BorderLayout.CENTER);
        add(c, BorderLayout.CENTER);
    }

    void buildStatus() {
        lblStatus = new Label("  Ready — click '+ New Session' to begin.");
        lblStatus.setBackground(new Color(25,25,55));
        lblStatus.setForeground(Color.WHITE);
        lblStatus.setFont(new Font("SansSerif",Font.PLAIN,12));
        lblStatus.setPreferredSize(new Dimension(0,28));
        add(lblStatus, BorderLayout.SOUTH);
    }

    void askSubject() {
        Dialog d = new Dialog(this,"New Session",true);
        d.setSize(400,170);
        d.setLayout(new BorderLayout(0,0));
        d.setBackground(new Color(245,245,248));

        Label hdr = new Label("  Subject / Class Name");
        hdr.setFont(new Font("SansSerif",Font.BOLD,13));
        hdr.setBackground(new Color(45,45,85));
        hdr.setForeground(Color.WHITE);
        hdr.setPreferredSize(new Dimension(0,32));

        Panel mid = new Panel(new BorderLayout(8,8));
        mid.setBackground(new Color(245,245,248));
        Label lbl = new Label("Enter subject (e.g. DBMS Lab, Java Period 3):");
        lbl.setFont(new Font("SansSerif",Font.PLAIN,13));
        TextField tf = new TextField();
        tf.setFont(new Font("SansSerif",Font.PLAIN,15));
        tf.setPreferredSize(new Dimension(0,34));
        mid.add(lbl, BorderLayout.NORTH);
        mid.add(tf, BorderLayout.CENTER);

        Panel btns = new Panel(new FlowLayout(FlowLayout.RIGHT,10,8));
        btns.setBackground(new Color(220,220,232));
        Button ok = new Button("Start"); ok.setFont(new Font("SansSerif",Font.BOLD,13));
        Button cancel = new Button("Cancel"); cancel.setFont(new Font("SansSerif",Font.PLAIN,12));
        ok.addActionListener(e -> { String s=tf.getText().trim(); if(!s.isEmpty()){d.dispose();start(s);} });
        tf.addActionListener(e -> { String s=tf.getText().trim(); if(!s.isEmpty()){d.dispose();start(s);} });
        cancel.addActionListener(e -> d.dispose());
        btns.add(cancel); btns.add(ok);

        d.add(hdr, BorderLayout.NORTH);
        d.add(mid, BorderLayout.CENTER);
        d.add(btns, BorderLayout.SOUTH);
        d.addWindowListener(new WindowAdapter(){public void windowClosing(WindowEvent e){d.dispose();}});
        d.setLocationRelativeTo(this);
        d.setVisible(true);
    }

    void start(String subject) {
        try {
            if (server!=null){ try{server.stop();}catch(Exception ex){} }
            Store.clear();
            Store.active = true;
            lastCount = 0;

            currentSid = db.newSession(subject);

            // Simple URL — no token
            String ip  = tfIP.getText().trim();
            String url = "http://" + ip + ":8080/attend";

            server = new Server(db, currentSid, 8080);
            qr.setContent(url);

            lblSubject.setText(subject);
            lblUrl.setText(url);
            liveList.removeAll(); rollIndex.clear();
            liveList.add("  Waiting for students to scan...");
            lblCount.setText("0 present");

            active  = true;
            seconds = 120;
            btnNew.setEnabled(false);
            btnStop.setEnabled(true);
            status("Active: " + subject + " | Students scan QR (same WiFi)");

            startTimer();
            startRefresh();

        } catch(Exception e) { status("Error: " + e.getMessage()); e.printStackTrace(); }
    }

    void startTimer() {
        if (timerThread!=null) timerThread.interrupt();
        timerThread = new Thread(() -> {
            while(active && seconds>0) {
                int s = seconds;
                String txt = String.format("%d:%02d remaining", s/60, s%60);
                Color c = s<30 ? new Color(200,70,40) : new Color(40,160,90);
                EventQueue.invokeLater(() -> { lblTimer.setText(txt); lblTimer.setForeground(c); });
                try { Thread.sleep(1000); } catch(InterruptedException e) { return; }
                seconds--;
            }
            if (active) EventQueue.invokeLater(this::expire);
        });
        timerThread.setDaemon(true);
        timerThread.start();
    }

    void startRefresh() {
        if (refreshThread!=null) refreshThread.interrupt();
        refreshThread = new Thread(() -> {
            while(active) {
                java.util.List<String[]> snap = Store.snapshot();
                int cnt = snap.size();
                if (cnt != lastCount) {
                    lastCount = cnt;
                    ArrayList<String> rows = new ArrayList<>();
                    ArrayList<String> rolls = new ArrayList<>();
                    for (int i=0; i<snap.size(); i++) {
                        String[] r = snap.get(i);
                        rows.add(String.format("%3d.  %-20s  %-10s  %s", i+1, r[0], r[1], r[2]));
                        rolls.add(r[1]);
                    }
                    final int fc = cnt;
                    final ArrayList<String> fr = rows, fk = rolls;
                    EventQueue.invokeLater(() -> {
                        liveList.removeAll(); rollIndex = fk;
                        if (fr.isEmpty()) liveList.add("  Waiting for students to scan...");
                        else for (String row : fr) liveList.add(row);
                        lblCount.setText(fc + " present");
                    });
                }
                try { Thread.sleep(500); } catch(InterruptedException e) { return; }
            }
        });
        refreshThread.setDaemon(true);
        refreshThread.start();
    }

    void expire() {
        active = false;
        Store.active = false;
        if (timerThread!=null) timerThread.interrupt();
        if (refreshThread!=null) refreshThread.interrupt();
        db.deactivate(currentSid);
        if (server!=null) { server.stop(); server=null; }
        lblTimer.setText("Expired");
        lblTimer.setForeground(new Color(160,50,50));
        btnNew.setEnabled(true);
        btnStop.setEnabled(false);
        loadHistory();
        status("Session ended.");
    }

    void stopSession() { if (active || currentSid>=0) expire(); }

    void loadHistory() {
        histList.removeAll();
        try {
            ResultSet rs = db.getSessions();
            while(rs.next())
                histList.add("["+rs.getInt("id")+"] "+rs.getString("subject")+" ("+rs.getInt("cnt")+")");
        } catch(Exception e) { e.printStackTrace(); }
    }

    void showHistory() {
        if (active) return;
        String sel = histList.getSelectedItem();
        if (sel==null) return;
        int id = Integer.parseInt(sel.substring(1,sel.indexOf(']')));
        currentSid = id;
        ArrayList<String> rows=new ArrayList<>(), rolls=new ArrayList<>();
        try {
            ResultSet rs = db.getAttendance(id);
            int n=0;
            while(rs.next()){
                n++;
                String t = rs.getString("marked_at");
                if (t!=null && t.length()>18) t = t.substring(11,19);
                rows.add(String.format("%3d.  %-20s  %-10s  %s",n,rs.getString("name"),rs.getString("roll"),t));
                rolls.add(rs.getString("roll"));
            }
        } catch(Exception e) { e.printStackTrace(); }
        liveList.removeAll(); rollIndex = rolls;
        if (rows.isEmpty()) liveList.add("  No records.");
        else for (String r : rows) liveList.add(r);
        lblCount.setText(rolls.size()+" present");
        lblSubject.setText("History"); lblTimer.setText("");
    }

    void deleteSession() {
        String sel = histList.getSelectedItem();
        if (sel==null) { status("Select a session."); return; }
        int id = Integer.parseInt(sel.substring(1,sel.indexOf(']')));
        if (id==currentSid && active) { status("Stop session first."); return; }
        db.deleteSession(id);
        liveList.removeAll(); rollIndex.clear(); lblCount.setText("0 present");
        currentSid=-1; loadHistory(); status("Session deleted.");
    }

    void deleteStudent() {
        int idx = liveList.getSelectedIndex();
        if (idx<0 || idx>=rollIndex.size()) { status("Select a student row."); return; }
        String roll = rollIndex.get(idx);
        if (currentSid<0) { status("No session."); return; }
        db.deleteRecord(currentSid, roll);
        Store.removeRoll(roll);
        lastCount = -1;
        if (!active) showHistory();
        loadHistory();
        status("Removed roll " + roll);
    }

    // Best IP detection: tries to route to an external address to pick correct adapter
    String getIP() {
        try (DatagramSocket s = new DatagramSocket()) {
            s.connect(InetAddress.getByName("8.8.8.8"), 80);
            return s.getLocalAddress().getHostAddress();
        } catch(Exception e) {}
        // fallback: enumerate interfaces
        try {
            Enumeration<NetworkInterface> ifaces = NetworkInterface.getNetworkInterfaces();
            while(ifaces.hasMoreElements()) {
                NetworkInterface ni = ifaces.nextElement();
                if (ni.isLoopback() || !ni.isUp()) continue;
                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while(addrs.hasMoreElements()) {
                    InetAddress a = addrs.nextElement();
                    if (a instanceof Inet4Address && !a.isLoopbackAddress())
                        return a.getHostAddress();
                }
            }
        } catch(Exception e) {}
        return "192.168.1.x";
    }

    void status(String s) { lblStatus.setText("  "+s); }

    public static void main(String[] args) { new App(); }
}
