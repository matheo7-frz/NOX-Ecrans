package com.math0235.noxecrans.client;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.InputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.stream.Stream;

/**
 * Bibliothèque de la télé : Musiques, Films et Séries.
 * Dossiers : .minecraft/noxecrans/musiques, films, series
 */
public final class Library {
    private Library() { }

    private static final String[] AUDIO = {".mp3", ".ogg", ".wav", ".m4a", ".aac", ".flac", ".opus", ".weba"};
    private static final String[] VIDEO = {".mp4", ".webm", ".mkv", ".mov", ".m4v", ".ogv", ".avi"};

    public static Path base() {
        return FabricLoader.getInstance().getGameDir().resolve("noxecrans");
    }

    private static Path configFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("noxecrans").resolve("bibliotheque.properties");
    }

    public static void init() {
        try {
            installOs();
            for (String d : new String[]{"musiques", "films", "series", "pages", "os", "fonds"}) {
                Files.createDirectories(base().resolve(d));
            }
            generateAll();
        } catch (Exception ignored) {
        }
    }

    /** Seulement les dossiers de la télé : noxecrans/musiques, films, series. Rien d'autre sur le PC. */
    private static List<Path> folders(String key) {
        List<Path> out = new ArrayList<>();
        out.add(base().resolve(key));
        return out;
    }

    private static boolean hasExt(Path p, String[] exts) {
        String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
        for (String e : exts) if (n.endsWith(e)) return true;
        return false;
    }

    private static String nice(Path p) {
        String n = p.getFileName().toString();
        int dot = n.lastIndexOf('.');
        if (dot > 0) n = n.substring(0, dot);
        return n.replace('_', ' ').trim();
    }

    private static final java.util.regex.Pattern SE = java.util.regex.Pattern.compile("(?i)S(\\d{1,2})[ ._-]?E(\\d{1,3})");
    private static final java.util.regex.Pattern JUNK = java.util.regex.Pattern.compile(
            "(?i)\\b(19\\d\\d|20\\d\\d|FRENCH|TRUEFRENCH|MULTI|VFF|VFQ|VOSTFR|VF|1080p|720p|2160p|4K|WEB|WEBRIP|WEB-DL|BLURAY|BDRIP|HDLIGHT|x264|x265|H264|H265|HEVC|AAC|mkv)\\b.*$");

    private static String cleanTitle(String raw) {
        String t = raw.replace('.', ' ').replace('_', ' ').trim();
        java.util.regex.Matcher y = java.util.regex.Pattern.compile("\\b(19\\d\\d|20\\d\\d)\\b").matcher(t);
        String year = y.find() ? y.group(1) : null;
        String c = JUNK.matcher(t).replaceFirst("").replaceAll("[\\s-]+$", "").trim();
        if (c.isEmpty()) c = t;
        return year != null && y.start() > 0 ? c + " (" + year + ")" : c;
    }

    private static int num(String s) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)").matcher(s);
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }

    private static List<Path> scan(String kind, String[] exts, int depth) {
        List<Path> out = new ArrayList<>();
        for (Path root : folders(kind)) {
            if (!Files.isDirectory(root)) continue;
            try (Stream<Path> s = Files.walk(root, depth)) {
                s.filter(Files::isRegularFile).filter(p -> hasExt(p, exts)).limit(4000).forEach(out::add);
            } catch (Exception ignored) {
            }
        }
        out.sort((a, b) -> a.toString().compareToIgnoreCase(b.toString()));
        return out;
    }

    /** Sous-titres à côté de la vidéo : MonFilm.srt, MonFilm.vtt, MonFilm.fr.srt... */
    private static String subtitle(Path video) {
        String name = video.getFileName().toString();
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name;
        for (String ext : new String[]{".fr.srt", ".fr.vtt", ".srt", ".vtt", ".fre.srt", ".french.srt"}) {
            Path st = video.resolveSibling(base + ext);
            if (Files.isRegularFile(st)) return rel(st);
        }
        return null;
    }

    /** Adresse relative depuis le dossier pages/ ou os/ (ex : ../films/Mon%20film.mp4). */
    private static String rel(Path f) {
        Path r = base().toAbsolutePath().normalize().relativize(f.toAbsolutePath().normalize());
        StringBuilder sb = new StringBuilder("..");
        for (Path seg : r) sb.append('/').append(java.net.URLEncoder.encode(seg.toString(), StandardCharsets.UTF_8).replace("+", "%20"));
        return sb.toString();
    }

    // ---------- NØX OS ----------
    private static final String OS_VERSION = "2";
    private static final String[] OS_FILES = {"lib/LICENSE-v86.txt", "lib/LICENSE-xterm.txt", "lib/addon-fit.js", "lib/libv86.js", "lib/v86.wasm", "lib/xterm.css", "lib/xterm.js", "linux.html", "linux/LICENSE-image.txt", "linux/PROVENANCE.md", "linux/bzimage", "linux/initrd.img", "linux/seabios.bin", "linux/vgabios.bin"};

    /** Copie NØX OS (et le Linux virtuel) du mod vers noxecrans/os, une seule fois. */
    public static void installOs() {
        Thread t = new Thread(() -> {
            try {
                Path os = base().resolve("os");
                Path ver = os.resolve(".version");
                if (Files.exists(ver) && Files.readString(ver).trim().equals(OS_VERSION)) return;
                for (String f : OS_FILES) {
                    try (InputStream in = Library.class.getResourceAsStream("/assets/noxecrans/os/" + f)) {
                        if (in == null) continue;
                        Path dest = os.resolve(f);
                        Files.createDirectories(dest.getParent());
                        Files.copy(in, dest, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    }
                }
                Files.writeString(ver, OS_VERSION);
            } catch (Exception ignored) {
            }
        }, "NOX-installation-OS");
        t.setDaemon(true);
        t.start();
    }

    public static String launcherUri() {
        return LocalServer.base() + "pages/smarttv.html";
    }

    public static String osUri() {
        return LocalServer.base() + "os/index.html";
    }

    private static Path rootOf(String kind, Path f) {
        for (Path r : folders(kind)) if (f.startsWith(r)) return r;
        return f.getParent();
    }

    /** Adresse de la télé ; route = "" (accueil), "films", "series", "musiques". */
    public static String pageUri(String route) {
        String r = route == null || route.equals("accueil") ? "" : route;
        // Servie par le mini serveur local (127.0.0.1) : les sous-titres et les miniatures marchent
        return LocalServer.base() + "pages/tv.html#" + r;
    }

    /** Recrée la télé façon Netflix avec tous tes fichiers. */
    public static void generateAll() {
        JsonObject data = new JsonObject();

        JsonArray films = new JsonArray();
        for (Path f : scan("films", VIDEO, 3)) {
            JsonObject o = new JsonObject();
            o.addProperty("t", cleanTitle(nice(f)));
            o.addProperty("u", rel(f));
            String stf = subtitle(f);
            if (stf != null) o.addProperty("st", stf);
            films.add(o);
        }
        data.add("films", films);

        // Séries : series/Nom/(Saison X/)épisode, ou épisodes en vrac nommés S01E01
        Map<String, Map<String, List<Path>>> shows = new LinkedHashMap<>();
        for (Path f : scan("series", VIDEO, 5)) {
            Path rel = rootOf("series", f).relativize(f);
            String file = nice(f);
            java.util.regex.Matcher m = SE.matcher(file);
            String show;
            if (rel.getNameCount() > 1) show = rel.getName(0).toString();
            else if (m.find() && m.start() > 0) show = cleanTitle(file.substring(0, m.start()));
            else show = "Autres";
            m = SE.matcher(file);
            String season;
            if (rel.getNameCount() > 2) season = rel.getName(1).toString();
            else if (m.find()) season = "Saison " + Integer.parseInt(m.group(1));
            else season = "Saison 1";
            shows.computeIfAbsent(show.trim(), k -> new java.util.TreeMap<>((a, b) -> num(a) != num(b) ? num(a) - num(b) : a.compareToIgnoreCase(b)))
                    .computeIfAbsent(season, k -> new ArrayList<>()).add(f);
        }
        JsonArray series = new JsonArray();
        for (Map.Entry<String, Map<String, List<Path>>> sh : shows.entrySet()) {
            JsonObject so = new JsonObject();
            so.addProperty("n", sh.getKey());
            JsonArray seasons = new JsonArray();
            for (Map.Entry<String, List<Path>> se : sh.getValue().entrySet()) {
                List<Path> eps = new ArrayList<>(se.getValue());
                eps.sort((a, b) -> {
                    java.util.regex.Matcher ma = SE.matcher(nice(a)), mb = SE.matcher(nice(b));
                    int ea = ma.find() ? Integer.parseInt(ma.group(2)) : num(nice(a));
                    int eb = mb.find() ? Integer.parseInt(mb.group(2)) : num(nice(b));
                    return ea != eb ? ea - eb : a.compareTo(b);
                });
                JsonObject seo = new JsonObject();
                seo.addProperty("n", se.getKey());
                JsonArray ea = new JsonArray();
                for (Path e : eps) {
                    String file = nice(e);
                    java.util.regex.Matcher m = SE.matcher(file);
                    String title = m.find() ? "Épisode " + Integer.parseInt(m.group(2)) : cleanTitle(file);
                    if (file.toUpperCase(Locale.ROOT).contains("FINAL")) title += " (final)";
                    JsonObject eo = new JsonObject();
                    eo.addProperty("t", title);
                    eo.addProperty("u", rel(e));
                    String ste = subtitle(e);
                    if (ste != null) eo.addProperty("st", ste);
                    ea.add(eo);
                }
                seo.add("e", ea);
                seasons.add(seo);
            }
            so.add("s", seasons);
            series.add(so);
        }
        data.add("series", series);

        JsonArray musiques = new JsonArray();
        for (Path f : scan("musiques", AUDIO, 3)) {
            JsonObject o = new JsonObject();
            o.addProperty("t", nice(f));
            o.addProperty("u", rel(f));
            musiques.add(o);
        }
        data.add("musiques", musiques);
        // Fonds d'écran perso du PC (dossier noxecrans/fonds)
        JsonArray fonds = new JsonArray();
        try (var st = Files.list(base().resolve("fonds"))) {
            st.filter(f -> f.getFileName().toString().toLowerCase(java.util.Locale.ROOT).matches(".*\\.(png|jpe?g|webp|gif)"))
                    .sorted().limit(40).forEach(f -> fonds.add(rel(f)));
        } catch (Exception ignored) {
        }
        data.add("fonds", fonds);

        try (InputStream in = Library.class.getResourceAsStream("/assets/noxecrans/tv/tv.html")) {
            if (in == null) return;
            String html = new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("%DATA%", data.toString());
            Files.createDirectories(base().resolve("pages"));
            Files.writeString(base().resolve("pages").resolve("tv.html"), html, StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
        // Accueil « télé connectée » (Netflix, HBO Max, YouTube... + tes films)
        try (InputStream in = Library.class.getResourceAsStream("/assets/noxecrans/tv/smarttv.html")) {
            if (in != null) {
                String html = new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("%DATA%", data.toString());
                Files.writeString(base().resolve("pages").resolve("smarttv.html"), html, StandardCharsets.UTF_8);
            }
        } catch (Exception ignored) {
        }
        for (String page : new String[]{"index.html"}) {
            try (InputStream in = Library.class.getResourceAsStream("/assets/noxecrans/os/" + page)) {
                if (in == null) continue;
                String html = new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("%DATA%", data.toString());
                Files.createDirectories(base().resolve("os"));
                Files.writeString(base().resolve("os").resolve(page), html, StandardCharsets.UTF_8);
            } catch (Exception ignored) {
            }
        }
    }

    public static boolean isTvUrl(String url) {
        return url != null && (url.startsWith("file:") && url.contains("/noxecrans/pages/tv.html")
                || url.startsWith("http://127.0.0.1:") && (url.contains("/pages/tv.html") || url.contains("/pages/smarttv.html")));
    }

    /** Copie les musiques du pack « NØX Musique » dans noxecrans/musiques (pour la télé). */
    public static void copyPackMusic(ResourceManager rm) {
        Optional<Resource> list = rm.getResource(com.math0235.noxecrans.NoxEcrans.id("musiques.json"));
        if (list.isEmpty()) return;
        List<String[]> todo = new ArrayList<>();
        try (Reader r = list.get().openAsReader()) {
            JsonArray arr = JsonParser.parseReader(r).getAsJsonArray();
            for (JsonElement el : arr) {
                JsonObject o = el.getAsJsonObject();
                if (o.has("fichier")) todo.add(new String[]{o.get("fichier").getAsString(), o.get("titre").getAsString()});
            }
        } catch (Exception e) {
            return;
        }
        Thread t = new Thread(() -> {
            for (String[] it : todo) {
                try {
                    String safe = it[1].replaceAll("[\\\\/:*?\"<>|]", "-");
                    Path dest = base().resolve("musiques").resolve(safe + ".ogg");
                    if (Files.exists(dest)) continue;
                    Files.createDirectories(dest.getParent());
                    Optional<Resource> res = rm.getResource(ResourceLocation.parse(it[0]));
                    if (res.isEmpty()) continue;
                    try (InputStream in = res.get().open(); OutputStream out = Files.newOutputStream(dest)) {
                        in.transferTo(out);
                    }
                } catch (Exception ignored) {
                }
            }
        }, "NOX-copie-musiques");
        t.setDaemon(true);
        t.start();
    }


}
