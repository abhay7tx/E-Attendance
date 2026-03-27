import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class Server {
    HttpServer hs;
    DB db;
    int sid;

    public Server(DB db, int sid, int port) throws Exception {
        this.db  = db;
        this.sid = sid;
        hs = HttpServer.create(new InetSocketAddress(port), 10);
        hs.createContext("/attend",  this::handleForm);
        hs.createContext("/submit",  this::handleSubmit);
        hs.createContext("/",        this::handleRoot);
        hs.setExecutor(java.util.concurrent.Executors.newFixedThreadPool(4));
        hs.start();
    }

    void handleRoot(HttpExchange ex) throws IOException {
        send(ex, "<h2 style='font-family:sans-serif'>Attendance server is running.</h2>");
    }

    void handleForm(HttpExchange ex) throws IOException {
        if (!Store.active) { send(ex, err("Session has ended. Ask your teacher to start a new one.")); return; }
        send(ex, form());
    }

    void handleSubmit(HttpExchange ex) throws IOException {
        if (!ex.getRequestMethod().equals("POST")) { send(ex, err("Bad request.")); return; }
        if (!Store.active) { send(ex, err("Session has ended.")); return; }

        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String,String> p = parse(body);
        String name = p.getOrDefault("name","").trim();
        String roll = p.getOrDefault("roll","").trim();

        if (name.isEmpty() || roll.isEmpty()) { send(ex, err("Name and Roll Number are required.")); return; }
        if (Store.hasRoll(roll))              { send(ex, already(roll)); return; }

        db.mark(sid, name, roll);
        Store.add(name, roll);
        send(ex, success(name, roll));
    }

    String form() {
        return "<!DOCTYPE html><html><head>" +
        "<meta name='viewport' content='width=device-width,initial-scale=1'>" +
        "<meta charset='UTF-8'><title>Attendance</title><style>" +
        "*{box-sizing:border-box;margin:0;padding:0}" +
        "body{font-family:-apple-system,sans-serif;background:#f0f0f5;" +
        "min-height:100vh;display:flex;align-items:center;justify-content:center;padding:16px}" +
        ".c{background:#fff;border-radius:16px;padding:32px 24px;width:100%;max-width:380px;" +
        "box-shadow:0 4px 24px rgba(0,0,0,.1)}" +
        "h2{font-size:20px;color:#2a2a4a;margin-bottom:8px}" +
        "p{font-size:14px;color:#888;margin-bottom:20px}" +
        "label{display:block;font-size:13px;font-weight:600;color:#555;margin-bottom:5px}" +
        "input{width:100%;padding:12px;border:1.5px solid #ddd;border-radius:10px;" +
        "font-size:16px;margin-bottom:14px;outline:none}" +
        "button{width:100%;padding:14px;background:#287850;color:#fff;border:none;" +
        "border-radius:10px;font-size:16px;font-weight:600;cursor:pointer}" +
        "</style></head><body><div class='c'>" +
        "<h2>\uD83D\uDCCB Mark Attendance</h2><p>Enter your details below.</p>" +
        "<form action='/submit' method='POST'>" +
        "<label>Full Name</label>" +
        "<input type='text' name='name' placeholder='Your full name' required autocomplete='name'>" +
        "<label>Roll Number</label>" +
        "<input type='text' name='roll' placeholder='e.g. 2301' required autocomplete='off'>" +
        "<button type='submit'>Submit</button>" +
        "</form></div></body></html>";
    }

    String success(String name, String roll) {
        return "<!DOCTYPE html><html><head>" +
        "<meta name='viewport' content='width=device-width,initial-scale=1'>" +
        "<meta charset='UTF-8'><title>Done</title><style>" +
        "body{font-family:-apple-system,sans-serif;background:#f0f5f0;" +
        "min-height:100vh;display:flex;align-items:center;justify-content:center}" +
        ".c{background:#fff;border-radius:16px;padding:40px 24px;max-width:380px;" +
        "width:90%;text-align:center;box-shadow:0 4px 24px rgba(0,0,0,.1)}" +
        "</style></head><body><div class='c'>" +
        "<div style='font-size:60px'>\u2705</div>" +
        "<h2 style='color:#287850;margin:12px 0 8px'>Marked!</h2>" +
        "<div style='font-size:18px;font-weight:600;color:#2a2a4a'>" + esc(name) + "</div>" +
        "<div style='color:#888;margin-top:4px;font-size:14px'>Roll: " + esc(roll) + "</div>" +
        "<div style='margin-top:20px;font-size:13px;color:#bbb'>You can close this page.</div>" +
        "</div></body></html>";
    }

    String already(String roll) {
        return "<!DOCTYPE html><html><head>" +
        "<meta name='viewport' content='width=device-width,initial-scale=1'>" +
        "<meta charset='UTF-8'><title>Already Marked</title><style>" +
        "body{font-family:-apple-system,sans-serif;background:#fffbf0;" +
        "min-height:100vh;display:flex;align-items:center;justify-content:center}" +
        ".c{background:#fff;border-radius:16px;padding:40px 24px;max-width:380px;" +
        "width:90%;text-align:center;box-shadow:0 4px 24px rgba(0,0,0,.1)}" +
        "</style></head><body><div class='c'>" +
        "<div style='font-size:56px'>\u26A0\uFE0F</div>" +
        "<h2 style='color:#c07820;margin:12px 0 8px'>Already Marked</h2>" +
        "<p style='color:#888'>Roll No <b>" + esc(roll) + "</b> is already recorded.</p>" +
        "</div></body></html>";
    }

    String err(String msg) {
        return "<!DOCTYPE html><html><head>" +
        "<meta name='viewport' content='width=device-width,initial-scale=1'>" +
        "<meta charset='UTF-8'><title>Error</title><style>" +
        "body{font-family:-apple-system,sans-serif;background:#fff0f0;" +
        "min-height:100vh;display:flex;align-items:center;justify-content:center}" +
        ".c{background:#fff;border-radius:16px;padding:40px 24px;max-width:380px;" +
        "width:90%;text-align:center;box-shadow:0 4px 24px rgba(0,0,0,.1)}" +
        "</style></head><body><div class='c'>" +
        "<div style='font-size:56px'>\u274C</div>" +
        "<h2 style='color:#c0392b;margin:12px 0 8px'>Error</h2>" +
        "<p style='color:#888'>" + esc(msg) + "</p>" +
        "</div></body></html>";
    }

    void send(HttpExchange ex, String html) throws IOException {
        byte[] b = html.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type","text/html; charset=utf-8");
        ex.sendResponseHeaders(200, b.length);
        try (OutputStream o = ex.getResponseBody()) { o.write(b); }
    }

    Map<String,String> parse(String body) {
        Map<String,String> m = new HashMap<>();
        for (String part : body.split("&")) {
            String[] kv = part.split("=",2);
            if (kv.length==2)
                try { m.put(URLDecoder.decode(kv[0],"UTF-8"), URLDecoder.decode(kv[1],"UTF-8")); }
                catch(Exception e){ m.put(kv[0],kv[1]); }
        }
        return m;
    }

    String esc(String s) {
        return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
    }

    public void stop() { hs.stop(0); }
}
