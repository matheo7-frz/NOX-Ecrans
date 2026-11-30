# NØX Écrans — fait par math_0235

Mod Minecraft **Fabric 1.21.1** : des écrans géants et un PC dans Minecraft.

## Ce que fait le mod
- **Bloc Écran** : pose plusieurs écrans côte à côte (un rectangle, tous tournés du même côté) → ils deviennent **un seul grand écran**.
- **Clic droit sur l'écran** → colle l'URL d'une **vidéo**, d'une **musique**, d'un **site**, ou tape un mot pour chercher sur **Google**. Fonctionne aussi avec un fichier du PC (`C:\Musique\son.mp3`).
- **« Contrôler l'écran »** → la souris et le clavier contrôlent le grand écran (cliquer sur Play, plein écran YouTube, etc.).
- **Bloc PC** : clic droit → un **vrai navigateur** s'ouvre (Google), avec barre d'adresse et boutons précédent / suivant.
- **Clic droit sur l'écran** = cliquer sur la page (lancer une vidéo, choisir un lien…). **Accroupi + clic droit** = menu de l'écran.
- **Son 3D** : le volume baisse quand on s'éloigne (et suit le réglage « Juke-box » du jeu).
- Menu de l'écran : **Pause / Lecture**, **Vidéo en plein écran**, **Volume − / +**.
- **Télécommande** : contrôle un écran de loin (jusqu'à 96 blocs). Recette : torche de redstone / écran / lingot de fer.
- Menu d'accueil NØX (fond et logo perso dans `config/noxecrans/`).
- L'URL est sauvegardée dans le monde et visible par tous les joueurs du serveur.

## Recettes
- **4 Écrans** : 3 lingots de fer / vitre – redstone – vitre / 3 lingots de fer
- **PC** : fer – écran – fer / redstone – diamant – redstone / 3 lingots de fer
- Ou dans l'onglet créatif **NØX Écrans**.

## Installation (CurseForge)
1. Profil **Fabric 1.21.1** (le même que pour les shaders NØX).
2. Avec **Add More Content**, installe **Fabric API** et **MCEF (Minecraft Chromium Embedded Framework)**.
3. Mets `nox-ecrans-1.0.0.jar` dans le dossier **mods** du profil.
4. Au premier lancement, MCEF télécharge le navigateur Chromium (une barre de chargement apparaît) : attends la fin.

## Compiler
Le .jar est compilé automatiquement par GitHub Actions à chaque push (onglet **Releases** du dépôt).
En local : `gradle build` (Java 21) → `build/libs/`.
