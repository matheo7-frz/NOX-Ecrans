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
 * + dossiers en plus dans config/noxecrans/bibliotheque.properties (ex : E:\filme).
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
            for (String d : new String[]{"musiques", "films", "series", "pages"}) {
                Files.createDirectories(base().resolve(d));
            }
            Path cfg = configFile();
            if (!Files.exists(cfg)) {
                Files.createDirectories(cfg.getParent());
                String films = Files.isDirectory(Paths.get("E:\\filme")) ? "E:\\\\filme" : "";
                String series = Files.isDirectory(Paths.get("E:\\serie")) ? "E:\\\\serie" : "";
                String musiques = Files.isDirectory(Paths.get("E:\\hardcor")) ? "E:\\\\hardcor" : "";
                String txt = "# NØX - Bibliothèque de la télé\n"
                        + "# Dossiers en plus, séparés par ;   Exemple : films=E:\\\\filme;D:\\\\Videos\n"
                        + "musiques=" + musiques + "\n"
                        + "films=" + films + "\n"
                        + "series=" + series + "\n";
                Files.writeString(cfg, txt, StandardCharsets.UTF_8);
            }
            generateAll();
        } catch (Exception ignored) {
        }
    }

    private static List<Path> folders(String key) {
        List<Path> out = new ArrayList<>();
        out.add(base().resolve(key));
        try {
            Properties p = new Properties();
            try (Reader r = Files.newBufferedReader(configFile(), StandardCharsets.UTF_8)) {
                p.load(r);
            }
            for (String s : p.getProperty(key, "").split(";")) {
                if (!s.isBlank()) out.add(Paths.get(s.trim()));
            }
        } catch (Exception ignored) {
        }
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

    private static final Map<String, Integer> COUNTS = new LinkedHashMap<>();

    public static String pageUri(String name) {
        return base().resolve("pages").resolve(name + ".html").toUri().toString();
    }

    /** Recrée toutes les pages de la télé (accueil + listes). */
    public static void generateAll() {
        page("musiques");
        page("films");
        page("series");
        String html = HOME
                .replace("%NM%", String.valueOf(COUNTS.getOrDefault("musiques", 0)))
                .replace("%NF%", String.valueOf(COUNTS.getOrDefault("films", 0)))
                .replace("%NS%", String.valueOf(COUNTS.getOrDefault("series", 0)));
        try {
            Files.writeString(base().resolve("pages").resolve("accueil.html"), html, StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    /** Crée la page de la bibliothèque et renvoie son adresse (file:///...). */
    public static String page(String kind) {
        boolean music = kind.equals("musiques");
        boolean series = kind.equals("series");
        String[] exts = music ? AUDIO : VIDEO;
        Map<String, List<String[]>> groups = new LinkedHashMap<>();
        int count = 0;
        for (Path root : folders(kind)) {
            if (!Files.isDirectory(root)) continue;
            try (Stream<Path> s = Files.walk(root, series ? 4 : 3)) {
                List<Path> files = s.filter(Files::isRegularFile).filter(p -> hasExt(p, exts))
                        .sorted((a, b) -> a.toString().compareToIgnoreCase(b.toString())).toList();
                for (Path f : files) {
                    if (count++ > 3000) break;
                    Path rel = root.relativize(f);
                    String group;
                    if (rel.getNameCount() > 1) {
                        StringBuilder sb = new StringBuilder();
                        for (int i = 0; i < rel.getNameCount() - 1; i++) {
                            if (i > 0) sb.append(" – ");
                            sb.append(rel.getName(i).toString());
                        }
                        group = sb.toString();
                    } else {
                        group = series ? "Autres" : "";
                    }
                    groups.computeIfAbsent(group, k -> new ArrayList<>())
                            .add(new String[]{nice(f), f.toUri().toString()});
                }
            } catch (Exception ignored) {
            }
        }

        COUNTS.put(kind, Math.max(0, Math.min(count, 3001)));
        JsonArray items = new JsonArray();
        for (Map.Entry<String, List<String[]>> g : groups.entrySet()) {
            for (String[] it : g.getValue()) {
                JsonObject o = new JsonObject();
                o.addProperty("t", it[0]);
                o.addProperty("u", it[1]);
                o.addProperty("g", g.getKey());
                items.add(o);
            }
        }
        String titre = music ? "MUSIQUES" : series ? "SÉRIES" : "FILMS";
        String vide = "Aucun fichier. Mets tes " + (music ? "musiques" : series ? "séries (un dossier par série)" : "films")
                + " dans : " + base().resolve(kind).toString().replace("\\", "\\\\");
        String html = TEMPLATE
                .replace("%TITRE%", titre)
                .replace("%MODE%", music ? "music" : "video")
                .replace("%VIDE%", new Gson().toJson(vide))
                .replace("%ITEMS%", items.toString());
        try {
            Path out = base().resolve("pages").resolve(kind + ".html");
            Files.writeString(out, html, StandardCharsets.UTF_8);
            return out.toUri().toString();
        } catch (Exception e) {
            return "";
        }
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

    private static final String HOME = """
<!doctype html><html><head><meta charset="utf-8"><title>Télé NØX</title><style>
*{box-sizing:border-box}
body{margin:0;height:100vh;background:radial-gradient(ellipse at 30% 20%,#3a1760 0%,#0c0912 60%);color:#fff;
  font-family:'Segoe UI',Arial,sans-serif;display:flex;flex-direction:column;overflow:hidden}
header{padding:4vh 5vw 0;display:flex;align-items:baseline;gap:2vw}
h1{margin:0;font-size:9vh;font-weight:900;letter-spacing:.5vh}
h1 b{color:#b050ff}
#clock{margin-left:auto;font-size:5vh;color:#d6c4f0;font-weight:700}
.sub{padding:0 5vw;color:#9a88b5;font-size:2.6vh}
.tiles{flex:1;display:flex;gap:3vw;padding:5vh 5vw 7vh}
.tile{flex:1;border-radius:2.5vh;background:linear-gradient(160deg,#2a1340,#140c1e);border:.4vh solid #4a2575;
  display:flex;flex-direction:column;justify-content:flex-end;padding:4vh 3vw;cursor:pointer;transition:transform .15s,border-color .15s;
  position:relative;overflow:hidden}
.tile:hover{transform:scale(1.04);border-color:#d08cff}
.tile .ic{position:absolute;top:3vh;right:2.5vw;font-size:16vh;opacity:.9}
.tile h2{margin:0;font-size:7vh;font-weight:900}
.tile p{margin:.5vh 0 0;font-size:3vh;color:#c9b6e6}
.m{background:linear-gradient(160deg,#5a1a6e,#160a20)} .f{background:linear-gradient(160deg,#6e1a2a,#200a10)} .s{background:linear-gradient(160deg,#1a3a6e,#0a1020)}
</style></head><body>
<header><h1>TÉLÉ <b>NØX</b></h1><div id="clock"></div></header>
<div class="sub">fait par math_0235</div>
<div class="tiles">
 <div class="tile m" onclick="location.href='musiques.html'"><div class="ic">🎵</div><h2>Musiques</h2><p>%NM% titres</p></div>
 <div class="tile f" onclick="location.href='films.html'"><div class="ic">🎬</div><h2>Films</h2><p>%NF% films</p></div>
 <div class="tile s" onclick="location.href='series.html'"><div class="ic">📺</div><h2>Séries</h2><p>%NS% épisodes</p></div>
</div>
<script>
function t(){const d=new Date();document.getElementById('clock').textContent=d.toLocaleTimeString('fr-FR',{hour:'2-digit',minute:'2-digit'});}
t();setInterval(t,10000);
</script></body></html>
""";

    private static final String TEMPLATE = """
<!doctype html><html><head><meta charset="utf-8"><title>NØX %TITRE%</title><style>
*{box-sizing:border-box}
body{margin:0;background:#0c0912;color:#eee;font-family:'Segoe UI',Arial,sans-serif;overflow:hidden;height:100vh}
header{height:84px;padding:0 32px;display:flex;align-items:center;gap:18px;font-size:40px;font-weight:900;letter-spacing:2px;
  background:linear-gradient(90deg,#2a0f45,#0c0912);border-bottom:2px solid #b050ff}
header b{color:#b050ff}
header small{margin-left:auto;font-size:18px;color:#9a88b5;font-weight:600;letter-spacing:0}
#list{position:absolute;top:84px;bottom:96px;left:0;right:0;overflow:auto;padding:12px 28px 24px}
.group{margin:22px 0 8px;color:#c98bff;font-weight:800;font-size:26px}
.item{display:flex;align-items:center;gap:14px;padding:14px 18px;margin:6px 0;border-left:5px solid #6a2aa0;background:#17101f;
  font-size:24px;cursor:pointer;border-radius:6px;transition:background .15s}
.item:hover{background:#2a1340;border-left-color:#d08cff}
.item.on{background:#3a1760;border-left-color:#ff4fd8}
.item i{color:#7d6a99;font-style:normal;width:46px;text-align:right}
#bar{position:absolute;bottom:0;left:0;right:0;height:96px;background:#120b1b;display:flex;align-items:center;gap:14px;
  padding:0 28px;border-top:2px solid #b050ff}
#now{flex:1;font-size:24px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;color:#fff}
#now span{color:#b050ff}
button{background:#2a1340;color:#fff;border:2px solid #6a2aa0;font-size:26px;min-width:64px;height:56px;border-radius:8px;cursor:pointer}
button:hover{border-color:#d08cff;background:#3a1760}
#prog{position:absolute;left:0;right:0;bottom:96px;height:5px;background:#24182f}
#prog div{height:100%;width:0;background:linear-gradient(90deg,#b050ff,#ff4fd8)}
#v{position:fixed;inset:0;width:100vw;height:100vh;background:#000;display:none;z-index:5}
#back{position:fixed;top:18px;left:18px;z-index:6;display:none;opacity:.85}
.empty{margin:60px auto;max-width:900px;text-align:center;font-size:26px;color:#9a88b5;line-height:1.5}
</style></head><body>
<header><button onclick="location.href='accueil.html'" style="font-size:22px;height:48px">⌂ Accueil</button>NØX <b>%TITRE%</b><small>fait par math_0235</small></header>
<div id="list"></div><div id="prog"><div></div></div>
<div id="bar"><button onclick="prev()">⏮</button><button id="pp" onclick="toggle()">⏯</button><button onclick="next()">⏭</button>
<button id="mix" onclick="shuffle=!shuffle;this.style.borderColor=shuffle?'#ff4fd8':''">🔀</button>
<div id="now">Choisis dans la liste…</div></div>
<video id="v" controls></video><button id="back" onclick="closeVideo()">✕ Liste</button><audio id="a"></audio>
<script>
const MODE="%MODE%", ITEMS=%ITEMS%, VIDE=%VIDE%;
let cur=-1, shuffle=false;
const list=document.getElementById('list'), a=document.getElementById('a'), v=document.getElementById('v');
const media=()=>MODE==='music'?a:v;
function render(){
  if(!ITEMS.length){list.innerHTML='<div class="empty">'+VIDE+'</div>';return;}
  let g=null,h='';
  ITEMS.forEach((it,i)=>{ if(it.g&&it.g!==g){g=it.g;h+='<div class="group">'+esc(g)+'</div>';}
    h+='<div class="item" id="it'+i+'" onclick="play('+i+')"><i>'+(i+1)+'</i>'+esc(it.t)+'</div>'; });
  list.innerHTML=h;
}
function esc(s){return s.replace(/[&<>"]/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[c]));}
function play(i){
  if(!ITEMS.length)return; cur=(i+ITEMS.length)%ITEMS.length;
  document.querySelectorAll('.item.on').forEach(e=>e.classList.remove('on'));
  const el=document.getElementById('it'+cur); if(el){el.classList.add('on');el.scrollIntoView({block:'center'});}
  const m=media(); m.src=ITEMS[cur].u; m.play();
  document.getElementById('now').innerHTML='<span>▶</span> '+esc(ITEMS[cur].t);
  if(MODE!=='music'){v.style.display='block';document.getElementById('back').style.display='block';}
}
function next(){play(shuffle?Math.floor(Math.random()*ITEMS.length):cur+1);}
function prev(){play(cur-1);}
function toggle(){const m=media(); if(cur<0){play(0);return;} m.paused?m.play():m.pause();}
function closeVideo(){v.pause();v.style.display='none';document.getElementById('back').style.display='none';}
[a,v].forEach(m=>{ m.addEventListener('ended',next);
  m.addEventListener('timeupdate',()=>{document.querySelector('#prog div').style.width=(m.duration?100*m.currentTime/m.duration:0)+'%';});
  m.addEventListener('error',()=>{document.getElementById('now').innerHTML='<span>⚠</span> Format non lu : '+esc(ITEMS[cur].t)+' (essaie MP4 ou WEBM)';});});
render();
</script></body></html>
""";
}
