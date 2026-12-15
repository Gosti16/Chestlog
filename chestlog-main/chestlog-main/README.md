# Chest Log (Fabric, Minecraft 1.21.1)

Rechts neben jedem Truhen-/Fass-GUI erscheint ein Buch-Icon. Klick -> Buch im Vanilla-Look
mit den letzten 10 Entnahmen aus genau dieser Truhe (Spieler, Datum, Item, Anzahl).

## Bauen
Voraussetzungen: JDK 21.

1. Gradle-Wrapper erzeugen (einmalig): `gradle wrapper --gradle-version 8.10.2`
   (Alternative: Projekt über https://fabricmc.net/develop/template/ für 1.21.1 erzeugen
   und `src/` sowie `gradle.properties` hierher kopieren.)
2. `./gradlew build`
3. Die Datei `build/libs/chestlog-1.0.0.jar` in den `mods`-Ordner legen
   (zusammen mit Fabric API für 1.21.1). Auf Servern muss die Mod auf Server UND Client liegen.

## Entwickeln / Testen
`./gradlew runClient` startet Minecraft mit der Mod.

## Ohne lokale Installation (GitHub)
Projekt in ein neues GitHub-Repo hochladen (inkl. Ordner `.github`) -> Tab "Actions" ->
Workflow "build" -> fertige `chestlog-1.0.0.jar` unter "Artifacts" herunterladen.
