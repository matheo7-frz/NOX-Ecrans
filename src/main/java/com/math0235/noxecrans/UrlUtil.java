package com.math0235.noxecrans;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Transforme ce que le joueur tape en vraie adresse web. */
public final class UrlUtil {
    private UrlUtil() { }

    public static String normalize(String raw) {
        String s = raw == null ? "" : raw.trim();
        if (s.isEmpty()) return "";
        // Adresse complète : https://..., file://...
        if (s.matches("(?i)^[a-z][a-z0-9+.-]*://.*")) return s;
        // Fichier sur le PC : C:\Musique\son.mp3
        if (s.matches("(?i)^[a-z]:[\\\\/].*")) return "file:///" + s.replace('\\', '/');
        // Site sans https : youtube.com/...
        if (!s.contains(" ") && s.contains(".")) return "https://" + s;
        // Sinon : recherche Google
        return "https://www.google.com/search?q=" + URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
