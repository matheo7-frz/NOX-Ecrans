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
            ServerSocket ss = new ServerSocket();
            ss.bind(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0));
            port = ss.getLocalPort();
            Thread t = new Thread(() -> {
                while (!ss.isClosed()) {
                    try {
                        Socket s = ss.accept();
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

            String path = URLDecoder.decode(req[1].split("\\?")[0].split("#")[0], StandardCharsets.UTF_8);
            String prefix = "/" + token + "/";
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
