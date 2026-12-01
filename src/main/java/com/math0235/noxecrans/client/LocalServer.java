package com.math0235.noxecrans.client;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Mini serveur web local pour NØX OS (et le Linux virtuel).
 * Il n'écoute QUE sur 127.0.0.1 (ton propre PC), avec un code secret dans l'adresse,
 * et ne sert QUE le dossier « noxecrans » du profil.
 */
public final class LocalServer {
    private LocalServer() { }

    private static int port = -1;
    private static String token;
    private static final ExecutorService POOL = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "NOX-serveur");
        t.setDaemon(true);
        return t;
    });

    public static synchronized String base() {
        if (port < 0) start();
        return "http://127.0.0.1:" + port + "/" + token + "/";
    }

    private static void start() {
        byte[] b = new byte[12];
        new SecureRandom().nextBytes(b);
        token = HexFormat.of().formatHex(b);
        try {
            // Toujours le même port quand c'est possible : les applis installées, notes, etc. restent d'une partie à l'autre
            ServerSocket ss = null;
            for (int p = 48235; p < 48245 && ss == null; p++) {
                try {
                    ServerSocket t = new ServerSocket();
                    t.bind(new InetSocketAddress(InetAddress.getLoopbackAddress(), p));
                    ss = t;
                } catch (Exception ignored) {
                }
            }
            if (ss == null) {
                ss = new ServerSocket();
                ss.bind(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0));
            }
            final ServerSocket fs = ss;
            port = ss.getLocalPort();
            Thread t = new Thread(() -> {
                while (!fs.isClosed()) {
                    try {
                        Socket s = fs.accept();
                        POOL.submit(() -> handle(s));
                    } catch (Exception ignored) {
                    }
                }
            }, "NOX-serveur-accept");
            t.setDaemon(true);
            t.start();
        } catch (Exception e) {
            port = 0;
        }
    }

    private static String mime(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        if (n.endsWith(".html")) return "text/html; charset=utf-8";
        if (n.endsWith(".js") || n.endsWith(".mjs")) return "text/javascript; charset=utf-8";
        if (n.endsWith(".css")) return "text/css; charset=utf-8";
        if (n.endsWith(".wasm")) return "application/wasm";
        if (n.endsWith(".json")) return "application/json";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return "image/jpeg";
        if (n.endsWith(".mp4") || n.endsWith(".m4v")) return "video/mp4";
        if (n.endsWith(".webm")) return "video/webm";
        if (n.endsWith(".mkv")) return "video/x-matroska";
        if (n.endsWith(".mp3")) return "audio/mpeg";
        if (n.endsWith(".ogg")) return "audio/ogg";
        if (n.endsWith(".wav")) return "audio/wav";
        if (n.endsWith(".m4a")) return "audio/mp4";
        return "application/octet-stream";
    }

    private static void send(OutputStream out, int code, String type, byte[] body) throws java.io.IOException {
        String h = "HTTP/1.1 " + code + " X\r\nContent-Type: " + type + "\r\nContent-Length: " + body.length
                + "\r\nAccess-Control-Allow-Origin: *\r\nCache-Control: no-cache\r\nConnection: close\r\n\r\n";
        out.write(h.getBytes(StandardCharsets.ISO_8859_1));
        out.write(body);
        out.flush();
    }

    private static byte[] readBody(InputStream in, long len, long max) throws java.io.IOException {
        if (len <= 0) return new byte[0];
        if (len > max) throw new java.io.IOException("trop gros");
        return in.readNBytes((int) len);
    }

    /** Sauvegarde de la machine Linux (dans noxecrans/os/sauvegarde, rien ailleurs). */
    private static void saveVm(InputStream in, long len, OutputStream out) throws java.io.IOException {
        if (len <= 0 || len > 1_200_000_000L) { send(out, 413, "text/plain", new byte[0]); return; }
        Path dir = Library.base().resolve("os/sauvegarde");
        Files.createDirectories(dir);
        Path tmp = dir.resolve("linux.state.tmp");
        try (OutputStream f = Files.newOutputStream(tmp)) {
            byte[] buf = new byte[1 << 16];
            long left = len;
            while (left > 0) {
                int n = in.read(buf, 0, (int) Math.min(buf.length, left));
                if (n < 0) break;
                f.write(buf, 0, n);
                left -= n;
            }
        }
        Files.move(tmp, dir.resolve("linux.state"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        send(out, 200, "text/plain", "ok".getBytes(StandardCharsets.UTF_8));
    }

    private static final java.net.http.HttpClient WEB = java.net.http.HttpClient.newBuilder()
            .followRedirects(java.net.http.HttpClient.Redirect.NORMAL)
            .connectTimeout(java.time.Duration.ofSeconds(15)).build();

    /** Une adresse de ton propre PC ou de ton réseau local : interdite à la machine virtuelle. */
    private static boolean interdit(String host) {
        try {
            for (InetAddress a : InetAddress.getAllByName(host)) {
                if (a.isLoopbackAddress() || a.isSiteLocalAddress() || a.isLinkLocalAddress() || a.isAnyLocalAddress()
                        || a.isMulticastAddress()) return true;
                byte[] b = a.getAddress();
                if (b.length == 4 && (b[0] & 0xff) == 100 && (b[1] & 0xc0) == 64) return true;     // 100.64.0.0/10
                if (b.length == 16 && (b[0] & 0xfe) == 0xfc) return true;                         // fc00::/7
            }
            return false;
        } catch (Exception e) {
            return true;
        }
    }

    /**
     * Internet pour le Linux virtuel : seulement des sites publics (http/https),
     * jamais ton PC ni ton réseau local. La machine virtuelle ne voit pas tes fichiers.
     */
    private static void proxy(String method, String query, InputStream in, long len, OutputStream out) throws java.io.IOException {
        String u = null;
        for (String kv : query.split("&")) {
            if (kv.startsWith("u=")) u = URLDecoder.decode(kv.substring(2), StandardCharsets.UTF_8);
        }
        java.net.URI uri;
        try {
            uri = u == null ? null : java.net.URI.create(u);
        } catch (Exception e) {
            uri = null;
        }
        if (uri == null || uri.getHost() == null || !("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))
                || interdit(uri.getHost())) {
            send(out, 403, "text/plain", "Interdit : seulement les sites publics".getBytes(StandardCharsets.UTF_8));
            return;
        }
        byte[] body = readBody(in, len, 64L << 20);
        try {
            var b = java.net.http.HttpRequest.newBuilder(uri).timeout(java.time.Duration.ofMinutes(3))
                    .header("User-Agent", "Mozilla/5.0 (NOX OS; Alpine Linux)");
            if (method.equals("POST") || method.equals("PUT")) b.method(method, java.net.http.HttpRequest.BodyPublishers.ofByteArray(body));
            else if (method.equals("HEAD")) b.method("HEAD", java.net.http.HttpRequest.BodyPublishers.noBody());
            else b.GET();
            var r = WEB.send(b.build(), java.net.http.HttpResponse.BodyHandlers.ofByteArray());
            if (interdit(r.uri().getHost())) {
                send(out, 403, "text/plain", new byte[0]);
                return;
            }
            String type = r.headers().firstValue("content-type").orElse("application/octet-stream");
            send(out, r.statusCode(), type, method.equals("HEAD") ? new byte[0] : r.body());
        } catch (Exception e) {
            send(out, 502, "text/plain", ("Erreur réseau : " + e.getMessage()).getBytes(StandardCharsets.UTF_8));
        }
    }

    private static void handle(Socket s) {
        try (s) {
            s.setSoTimeout(20000);
            InputStream in = s.getInputStream();
            ByteArrayOutputStream head = new ByteArrayOutputStream();
            int c, state = 0;
            while ((c = in.read()) != -1 && head.size() < 16384) {
                head.write(c);
                state = (c == '\r' || c == '\n') ? state + 1 : 0;
                if (state >= 4) break;
            }
            String[] lines = head.toString(StandardCharsets.ISO_8859_1).split("\r\n");
            String[] req = lines[0].split(" ");
            if (req.length < 2) return;
            String method = req[0];
            String range = null;
            for (String l : lines) {
                if (l.toLowerCase(Locale.ROOT).startsWith("range:")) range = l.substring(6).trim();
            }
            OutputStream out = new BufferedOutputStream(s.getOutputStream());

            String rawPath = req[1].split("#")[0];
            String query = rawPath.contains("?") ? rawPath.substring(rawPath.indexOf('?') + 1) : "";
            String path = URLDecoder.decode(rawPath.split("\\?")[0], StandardCharsets.UTF_8);
            String prefix = "/" + token + "/";
            long bodyLen = 0;
            for (String l : lines) {
                if (l.toLowerCase(Locale.ROOT).startsWith("content-length:")) {
                    try { bodyLen = Long.parseLong(l.substring(15).trim()); } catch (NumberFormatException ignored) { }
                }
            }
            if (path.equals(prefix + "proxy")) {
                proxy(method, query, in, bodyLen, out);
                return;
            }
            // Messagerie du PC <-> LUX
            if (path.equals(prefix + "lux-send")) {
                String t = null;
                for (String kv : query.split("&")) if (kv.startsWith("t=")) t = URLDecoder.decode(kv.substring(2), StandardCharsets.UTF_8);
                if (t != null && !t.isBlank() && t.length() <= 300) {
                    String txt = t;
                    net.minecraft.client.Minecraft.getInstance().execute(() -> LuxClient.message(txt, true));
                }
                send(out, 200, "text/plain", "ok".getBytes(StandardCharsets.UTF_8));
                return;
            }
            if (path.equals(prefix + "lux-poll")) {
                send(out, 200, "application/json; charset=utf-8", LuxClient.pollPc().getBytes(StandardCharsets.UTF_8));
                return;
            }
            if (path.equals(prefix + "vm-save") && method.equals("POST")) {
                saveVm(in, bodyLen, out);
                return;
            }
            if (path.equals(prefix + "vm-reset") && method.equals("POST")) {
                Files.deleteIfExists(Library.base().resolve("os/sauvegarde/linux.state"));
                send(out, 200, "text/plain", "ok".getBytes(StandardCharsets.UTF_8));
                return;
            }
            Path root = Library.base().toAbsolutePath().normalize();
            Path file = path.startsWith(prefix) ? root.resolve(path.substring(prefix.length())).normalize() : null;
            if (file == null || !file.startsWith(root) || !Files.isRegularFile(file)) {
                out.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".getBytes(StandardCharsets.ISO_8859_1));
                out.flush();
                return;
            }
            long size = Files.size(file);
            long start = 0, end = size - 1;
            boolean partial = false;
            if (range != null && range.startsWith("bytes=")) {
                String[] r = range.substring(6).split("-", 2);
                try {
                    if (!r[0].isEmpty()) start = Long.parseLong(r[0]);
                    if (r.length > 1 && !r[1].isEmpty()) end = Math.min(Long.parseLong(r[1]), size - 1);
                    if (r[0].isEmpty() && r.length > 1) { start = Math.max(0, size - Long.parseLong(r[1])); end = size - 1; }
                    partial = start <= end;
                } catch (NumberFormatException ignored) {
                }
            }
            long len = Math.max(0, end - start + 1);
            String h = (partial ? "HTTP/1.1 206 Partial Content\r\n" : "HTTP/1.1 200 OK\r\n")
                    + "Content-Type: " + mime(file.getFileName().toString()) + "\r\n"
                    + "Content-Length: " + len + "\r\n"
                    + "Accept-Ranges: bytes\r\n"
                    + (partial ? "Content-Range: bytes " + start + "-" + end + "/" + size + "\r\n" : "")
                    + "Cache-Control: no-cache\r\nConnection: close\r\n\r\n";
            out.write(h.getBytes(StandardCharsets.ISO_8859_1));
            if (!method.equals("HEAD")) {
                try (RandomAccessFile raf = new RandomAccessFile(file.toFile(), "r")) {
                    raf.seek(start);
                    byte[] buf = new byte[65536];
                    long left = len;
                    while (left > 0) {
                        int n = raf.read(buf, 0, (int) Math.min(buf.length, left));
                        if (n < 0) break;
                        out.write(buf, 0, n);
                        left -= n;
                    }
                }
            }
            out.flush();
        } catch (Exception ignored) {
        }
    }
}
