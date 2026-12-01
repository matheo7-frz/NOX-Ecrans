package com.math0235.noxecrans.client;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.math0235.noxecrans.NoxEcrans;
import com.math0235.noxecrans.ScreenBlock;
import com.math0235.noxecrans.SetUrlPayload;
import com.math0235.noxecrans.creature.LuxPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * LUX côté joueur : comprend ce que tu écris (F8 ou messagerie du PC), envoie les ordres,
 * répond en français (texte + voix). Avec une clé API dans config/noxecrans/lux.properties, il répond avec une IA.
 */
public final class LuxClient {
    private LuxClient() { }

    private static final Properties CFG = new Properties();
    private static final List<String[]> HISTO = new ArrayList<>();
    private static final HttpClient WEB = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();

    private static Path cfgFile() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config/noxecrans/lux.properties");
    }

    public static void load() {
        try {
            Path f = cfgFile();
            if (!Files.exists(f)) {
                Files.createDirectories(f.getParent());
                Files.writeString(f, String.join("\n",
                        "# Réglages de LUX (NØX Écrans)",
                        "# voix = true pour qu'il parle avec la voix française de Windows",
                        "voix=true",
                        "volume=1.0",
                        "# Pour donner une IA à LUX : colle ta clé API Anthropic (Claude) après le =",
                        "# Ne la partage avec personne. Laisse vide pour un LUX sans IA.",
                        "cle_api=",
                        "modele=claude-haiku-5-5", ""), StandardCharsets.UTF_8);
            }
            try (var r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
                CFG.clear();
                CFG.load(r);
            }
        } catch (Exception e) {
            NoxEcrans.LOGGER.warn("Réglages de LUX : {}", e.toString());
        }
    }

    public static boolean voix() {
        return !"false".equalsIgnoreCase(CFG.getProperty("voix", "true").trim());
    }

    public static void setVoix(boolean on) {
        CFG.setProperty("voix", String.valueOf(on));
        try {
            List<String> lines = new ArrayList<>(Files.readAllLines(cfgFile(), StandardCharsets.UTF_8));
            boolean done = false;
            for (int i = 0; i < lines.size(); i++) if (lines.get(i).startsWith("voix=")) { lines.set(i, "voix=" + on); done = true; }
            if (!done) lines.add("voix=" + on);
            Files.write(cfgFile(), lines, StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    public static double volume() {
        try { return Double.parseDouble(CFG.getProperty("volume", "1.0").trim()); } catch (Exception e) { return 1.0; }
    }

    private static String key() {
        return CFG.getProperty("cle_api", "").trim();
    }

    public static boolean hasAi() {
        return key().length() > 20;
    }

    public static void info(String msg) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> { if (mc.player != null) mc.player.displayClientMessage(Component.literal(msg), false); });
    }

    private static final java.util.concurrent.ConcurrentLinkedQueue<String> PC_REPLIES = new java.util.concurrent.ConcurrentLinkedQueue<>();

    /** Réponses de LUX en attente pour la messagerie du PC (lues par la page toutes les secondes). */
    public static String pollPc() {
        JsonArray a = new JsonArray();
        String r;
        while ((r = PC_REPLIES.poll()) != null) a.add(r);
        return a.toString();
    }

    /** LUX parle : chat du jeu + voix + messagerie du PC. */
    public static void reply(String text, boolean toPc) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.player != null) mc.player.displayClientMessage(Component.literal("§d[LUX] §f" + text), false);
            if (toPc) PC_REPLIES.add(text);
        });
        LuxVoice.speak(text);
    }

    // ---------- compréhension simple (sans IA) ----------
    private static String norm(String s) {
        return Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    private static final String[][] MOTS = {
            {"partir", "va t'en|va-t'en|vas-y rentre|rentre chez toi|au revoir|bye|degage|casse toi|a plus"},
            {"invoque", "coucou|salut|bonjour|bonsoir|hey|yo |wesh|viens chez moi|t'es ou|tu es ou|rejoins|invoque"},
            {"viens", "viens|ici|reviens|approche"},
            {"assis", "assis|assieds|reste|attends|attend |bouge pas|stop"},
            {"suis", "suis-moi|suis moi|suivre|suis |on y va|allez viens|avec moi"},
            {"chaine", "chaine|zappe|zapper|change|suivant|episode suivant"},
            {"pause", "pause|arrete la tele|arrete le film"},
            {"musique", "musique|chanson|son "},
            {"film", "film|regarde|tele|serie"},
            {"danse", "danse|danser|fete|floss"},
            {"saute", "saute|sauter|jump"},
            {"paix", "paix|calme|attaque pas|n'attaque"},
            {"defend", "defends|defend|protege|attaque|tue"}};

    public static List<String> parse(String text) {
        String t = " " + norm(text) + " ";
        Set<String> out = new LinkedHashSet<>();
        for (String[] m : MOTS) {
            for (String w : m[1].split("\\|")) {
                if (t.contains(w)) {
                    out.add(m[0]);
                    break;
                }
            }
        }
        if (out.contains("chaine") || out.contains("pause") || out.contains("musique")) out.remove("film");
        if (out.contains("paix")) out.remove("defend");
        if (out.contains("partir")) { out.clear(); out.add("partir"); }
        if (out.contains("invoque")) out.remove("viens");
        return new ArrayList<>(out);
    }

    private static String reponse(List<String> cmds, String text) {
        String t = norm(text);
        if (cmds.isEmpty()) {
            if (t.contains("ca va") || t.contains("comment tu vas")) return "Ça va super, merci ! Et toi ?";
            if (t.contains("qui es") || t.contains("t'es qui")) return "Je suis LUX, ton compagnon NØX. Dis-moi quoi faire !";
            if (t.contains("merci")) return "De rien, c'est normal !";
            return "Je n'ai pas compris. Essaie : viens, suis-moi, assis, regarde un film, change de chaîne, pause, danse, protège-moi.";
        }
        List<String> r = new ArrayList<>();
        for (String c : cmds) {
            r.add(switch (c) {
                case "invoque" -> t.contains("ca va") ? "Coucou ! Ça va super et toi ? J'arrive chez toi !" : "Coucou ! J'arrive chez toi !";
                case "viens" -> "J'arrive !";
                case "suis" -> "Je te suis partout.";
                case "assis" -> "Ok, je t'attends ici.";
                case "film" -> "Allez, on se met un film !";
                case "chaine" -> "Je change !";
                case "pause" -> "Pause.";
                case "musique" -> "Un peu de musique !";
                case "danse" -> "Regarde-moi danser !";
                case "saute" -> "Hop !";
                case "defend" -> "Je te protège contre les monstres.";
                case "paix" -> "D'accord, je reste calme.";
                case "partir" -> "À plus ! Écris-moi sur le PC si tu as besoin de moi.";
                default -> "Ok !";
            });
        }
        return String.join(" ", r);
    }

    /** Message écrit à LUX (F8 ou PC). */
    public static void message(String text, boolean fromPc) {
        if (text == null || text.isBlank()) return;
        if (hasAi()) {
            ai(text, fromPc);
            return;
        }
        List<String> cmds = parse(text);
        reply(reponse(cmds, text), fromPc);
        for (String c : cmds) run(c);
    }

    /** Exécute un ordre : côté serveur (LUX bouge) + télé côté joueur. */
    public static void run(String c) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        ClientPlayNetworking.send(new LuxPayload(c));
        BlockPos tv = screenNear(mc);
        if (tv == null) return;
        switch (c) {
            case "film" -> { Library.generateAll(); ClientPlayNetworking.send(new SetUrlPayload(tv, Library.launcherUri())); }
            case "musique" -> { Library.generateAll(); ClientPlayNetworking.send(new SetUrlPayload(tv, Library.pageUri("musiques"))); }
            case "chaine" -> BrowserManager.remote(tv, null, null, "next");
            case "pause" -> BrowserManager.remote(tv, null, null, "pause");
            default -> { }
        }
    }

    private static BlockPos screenNear(Minecraft mc) {
        BlockPos c = mc.player.blockPosition(), best = null;
        double bd = Double.MAX_VALUE;
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-14, -4, -14), c.offset(14, 6, 14))) {
            BlockState st = mc.level.getBlockState(q);
            if (st.getBlock() instanceof ScreenBlock && st.hasProperty(ScreenBlock.FACING)) {
                double d = q.distSqr(c);
                if (d < bd) { bd = d; best = q.immutable(); }
            }
        }
        return best == null ? null : ScreenBlock.findMaster(mc.level, best, mc.level.getBlockState(best).getValue(ScreenBlock.FACING));
    }

    // ---------- IA (avec ta propre clé, gardée sur ton PC) ----------
    private static final Pattern CMD = Pattern.compile("\\[\\[(\\w+)]]");
    private static final String SYSTEME = "Tu es LUX, le compagnon de Matheo (pseudo math_0235) dans son monde Minecraft moddé NØX. "
            + "Tu parles uniquement français, de façon courte (1 à 2 phrases), gentille et fun, comme un pote. "
            + "Tu peux agir dans le jeu en ajoutant à la fin de ta réponse une ou plusieurs balises parmi : "
            + "[[invoque]] (venir chez lui à pied et toquer, si tu n'es pas encore là), [[viens]], [[suis]], [[assis]], [[film]] (allumer la télé et t'asseoir devant), "
            + "[[chaine]] (changer de chaîne / épisode suivant), [[pause]], [[musique]], [[danse]], [[saute]], [[defend]], [[paix]], [[partir]]. "
            + "N'utilise une balise que si on te le demande ou si c'est évident. N'invente pas d'autres balises.";

    private static void ai(String text, boolean fromPc) {
        String model = CFG.getProperty("modele", "claude-haiku-5-5").trim();
        JsonObject body = new JsonObject();
        body.addProperty("model", model);
        body.addProperty("max_tokens", 300);
        body.addProperty("system", SYSTEME);
        JsonArray msgs = new JsonArray();
        synchronized (HISTO) {
            for (String[] h : HISTO) {
                JsonObject m = new JsonObject();
                m.addProperty("role", h[0]);
                m.addProperty("content", h[1]);
                msgs.add(m);
            }
        }
        JsonObject u = new JsonObject();
        u.addProperty("role", "user");
        u.addProperty("content", text);
        msgs.add(u);
        body.add("messages", msgs);
        HttpRequest req = HttpRequest.newBuilder(URI.create("https://api.anthropic.com/v1/messages"))
                .timeout(Duration.ofSeconds(40))
                .header("x-api-key", key())
                .header("anthropic-version", "2023-06-01")
                .header("content-type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8)).build();
        WEB.sendAsync(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).whenComplete((res, err) -> {
            if (err != null || res == null || res.statusCode() != 200) {
                NoxEcrans.LOGGER.warn("IA de LUX : {}", err != null ? err.toString() : res.statusCode() + " " + res.body());
                info("§7(L'IA de LUX ne répond pas : vérifie ta clé dans config/noxecrans/lux.properties. Je réponds sans IA.)");
                List<String> cmds = parse(text);
                reply(reponse(cmds, text), fromPc);
                Minecraft.getInstance().execute(() -> cmds.forEach(LuxClient::run));
                return;
            }
            try {
                JsonObject o = JsonParser.parseString(res.body()).getAsJsonObject();
                StringBuilder sb = new StringBuilder();
                for (var c : o.getAsJsonArray("content")) {
                    JsonObject co = c.getAsJsonObject();
                    if ("text".equals(co.get("type").getAsString())) sb.append(co.get("text").getAsString());
                }
                String full = sb.toString().trim();
                List<String> cmds = new ArrayList<>();
                Matcher m = CMD.matcher(full);
                while (m.find()) cmds.add(m.group(1).toLowerCase(Locale.ROOT));
                String say = CMD.matcher(full).replaceAll("").replaceAll("\\s+", " ").trim();
                synchronized (HISTO) {
                    HISTO.add(new String[]{"user", text});
                    HISTO.add(new String[]{"assistant", full});
                    while (HISTO.size() > 16) HISTO.remove(0);
                }
                reply(say.isEmpty() ? "Ok !" : say, fromPc);
                Minecraft.getInstance().execute(() -> cmds.forEach(LuxClient::run));
            } catch (Exception e) {
                reply("Oups, j'ai buggé. Redis-moi ?", fromPc);
            }
        });
    }
}
