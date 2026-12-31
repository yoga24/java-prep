package com.prepdesk.runner;

import com.sun.net.httpserver.*;
import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/** Test page and a small link between Monaco and the completion service. Reachable only from this computer. */
public final class MonacoBridge {
    static final int LIMIT_MS = 1000, MAX = 200_000;
    static CompletionTest.Service service; static Path classes;
    static final AtomicLong newest = new AtomicLong(); static final AtomicInteger skipped = new AtomicInteger(), restarts = new AtomicInteger();

    static synchronized String complete(long seq, int release, String text, int cursor) throws Exception {
        if (seq < newest.get()) { skipped.incrementAndGet(); return "[]"; }     // a newer request is waiting
        if (service == null || !service.p.isAlive()) service = new CompletionTest.Service(classes);
        String r = null;
        try { r = service.askAt(release, text, cursor, LIMIT_MS); } catch (TimeoutException | ExecutionException e) { }
        if (r == null) {
            service.close(); restarts.incrementAndGet(); service = new CompletionTest.Service(classes);
            service.askAt(release, CompletionTest.BEFORE + "s. }}", CompletionTest.BEFORE.length() + 2, 5000);
            return null;
        }
        var j = new StringJoiner(",", "[", "]");
        if (r.startsWith("OK\t") && r.length() > 3) for (String x : r.substring(3).split("\t")) { String[] f = x.split("\\|", 3); j.add("[" + q(f[0]) + "," + q(f[1]) + "," + q(f[2]) + "]"); }
        return j.toString();
    }
    static String q(String s) { var b = new StringBuilder("\""); for (char c : s.toCharArray()) { if (c == '"' || c == '\\') b.append('\\').append(c); else if (c < 32) b.append(String.format("\\u%04x", (int) c)); else b.append(c); } return b.append('"').toString(); }

    public static void main(String[] a) throws Exception {
        classes = Path.of(a[0]).toRealPath(); Path vs = Path.of(a[1]).toRealPath(), page = Path.of(a[2]).toRealPath(); int port = Integer.parseInt(a[3]);
        String host = "127.0.0.1:" + port;
        service = new CompletionTest.Service(classes); service.askAt(21, "class A { String s = \"\". }", 23, 5000);
        var http = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 0);
        http.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        http.createContext("/", x -> {
            try (x) {
                String path = x.getRequestURI().getPath(), origin = x.getRequestHeaders().getFirst("Origin");
                if (!host.equals(x.getRequestHeaders().getFirst("Host")) || origin != null && !origin.equals("http://" + host)) { send(x, 403, "text/plain", new byte[0]); return; }
                if (path.equals("/complete") && x.getRequestMethod().equals("POST") && origin != null) {
                    var p = new HashMap<String, String>(); for (String s : x.getRequestURI().getQuery().split("&")) p.put(s.substring(0, s.indexOf('=')), s.substring(s.indexOf('=') + 1));
                    long seq = Long.parseLong(p.get("seq")); newest.accumulateAndGet(seq, Math::max);
                    byte[] body = x.getRequestBody().readNBytes(MAX + 1);
                    if (body.length > MAX) { send(x, 413, "text/plain", new byte[0]); return; }
                    String text = new String(body, StandardCharsets.UTF_8); int cursor = Integer.parseInt(p.get("cursor")), release = Integer.parseInt(p.get("release"));
                    if (cursor < 0 || cursor > text.length() || !Set.of(17, 21, 25).contains(release)) { send(x, 400, "text/plain", new byte[0]); return; }
                    String r = complete(seq, release, text, cursor);
                    send(x, r == null ? 503 : 200, "application/json", r == null ? new byte[0] : r.getBytes(StandardCharsets.UTF_8));
                } else if (path.equals("/state")) send(x, 200, "application/json", ("{\"pid\":" + service.p.pid() + ",\"skipped\":" + skipped + ",\"restarts\":" + restarts + "}").getBytes());
                else if (path.equals("/cases")) {
                    var j = new StringJoiner(",", "[", "]");
                    for (String file : List.of("cases.txt", "cases-unseen.txt")) for (String l : Files.readAllLines(page.resolve("../autocomplete/" + file))) {
                        if (l.startsWith("#") || l.isBlank()) continue;
                        String[] f = l.split(";", 4); String t = CompletionTest.text(f[3]); int at = t.indexOf('§');
                        j.add("{\"id\":" + q(f[0]) + ",\"min\":" + f[1] + ",\"expect\":" + q(f[2]) + ",\"before\":" + q(t.substring(0, at)).replace("\n", "\\n") + ",\"after\":" + q(t.substring(at + 1)) + "}");
                    }
                    send(x, 200, "application/json", j.toString().getBytes(StandardCharsets.UTF_8));
                } else {
                    Path root = path.startsWith("/vs/") ? vs : page, f = root.resolve(path.equals("/") ? "page.html" : path.startsWith("/vs/") ? path.substring(4) : path.substring(1)).normalize();
                    if (!f.startsWith(root) || !Files.isRegularFile(f)) { send(x, 404, "text/plain", new byte[0]); return; }
                    String n = f.toString(); send(x, 200, n.endsWith(".js") ? "text/javascript" : n.endsWith(".css") ? "text/css" : n.endsWith(".html") ? "text/html; charset=utf-8" : "application/octet-stream", Files.readAllBytes(f));
                }
            } catch (Exception e) { e.printStackTrace(); }
        });
        http.start(); System.out.println("http://" + host);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> service.close()));
    }
    static void send(HttpExchange x, int code, String type, byte[] b) throws IOException {
        var h = x.getResponseHeaders(); h.set("Content-Type", type); h.set("Cache-Control", "no-store"); h.set("X-Content-Type-Options", "nosniff");
        h.set("Content-Security-Policy", "default-src 'none'; script-src 'self'; style-src 'self' 'unsafe-inline'; font-src 'self' data:; img-src 'self' data:; connect-src 'self'; worker-src 'self' blob:");
        x.sendResponseHeaders(code, b.length == 0 ? -1 : b.length); if (b.length > 0) x.getResponseBody().write(b);
    }
}
