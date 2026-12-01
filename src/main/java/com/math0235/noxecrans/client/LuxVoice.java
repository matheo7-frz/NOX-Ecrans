package com.math0235.noxecrans.client;

import com.math0235.noxecrans.NoxEcrans;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Voix de LUX : la voix française déjà installée dans Windows (Hortense, Paul, Julie...).
 * Le texte passe par un fichier temporaire, jamais par la ligne de commande.
 */
public final class LuxVoice {
    private LuxVoice() { }

    private static final ExecutorService ONE = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "LUX-voix");
        t.setDaemon(true);
        return t;
    });
    private static boolean pasDeVoixFr = false;

    private static final String SCRIPT = String.join("\n",
            "param([string]$in,[string]$out)",
            "Add-Type -AssemblyName System.Speech",
            "$s = New-Object System.Speech.Synthesis.SpeechSynthesizer",
            "$v = $s.GetInstalledVoices() | Where-Object { $_.Enabled -and $_.VoiceInfo.Culture.Name -like 'fr*' } | Select-Object -First 1",
            "if (-not $v) { exit 3 }",
            "$s.SelectVoice($v.VoiceInfo.Name)",
            "$s.Rate = 1",
            "$s.SetOutputToWaveFile($out)",
            "$s.Speak([System.IO.File]::ReadAllText($in, [System.Text.Encoding]::UTF8))",
            "$s.Dispose()");

    public static void speak(String text) {
        if (!LuxClient.voix() || pasDeVoixFr || text == null || text.isBlank()) return;
        if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")) return;
        String clean = text.replaceAll("§.", "").replaceAll("[*_#`]", "").replaceAll("[\\p{So}\\p{Cn}]", "").trim();
        if (clean.length() > 400) clean = clean.substring(0, 400);
        final String t = clean;
        ONE.execute(() -> {
            try {
                Path dir = Files.createTempDirectory("noxlux");
                Path in = dir.resolve("texte.txt"), out = dir.resolve("voix.wav"), ps = dir.resolve("voix.ps1");
                Files.writeString(in, t, StandardCharsets.UTF_8);
                Files.writeString(ps, SCRIPT, StandardCharsets.UTF_8);
                Process p = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass",
                        "-File", ps.toString(), "-in", in.toString(), "-out", out.toString())
                        .redirectErrorStream(true).start();
                p.getInputStream().readAllBytes();
                int code = p.waitFor();
                if (code == 3) {
                    pasDeVoixFr = true;
                    LuxClient.info("§7(Pas de voix française dans Windows : Paramètres > Heure et langue > Voix > ajouter le français.)");
                    return;
                }
                if (!Files.exists(out)) return;
                try (AudioInputStream ais = AudioSystem.getAudioInputStream(out.toFile())) {
                    Clip clip = AudioSystem.getClip();
                    clip.open(ais);
                    try {
                        FloatControl g = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                        g.setValue(Math.max(g.getMinimum(), 20f * (float) Math.log10(Math.max(0.05, LuxClient.volume()))));
                    } catch (Exception ignored) {
                    }
                    clip.start();
                    Thread.sleep(Math.max(200, clip.getMicrosecondLength() / 1000 + 100));
                    clip.close();
                }
                Files.deleteIfExists(in);
                Files.deleteIfExists(out);
                Files.deleteIfExists(ps);
                Files.deleteIfExists(dir);
            } catch (Exception e) {
                NoxEcrans.LOGGER.warn("Voix de LUX : {}", e.toString());
            }
        });
    }
}
