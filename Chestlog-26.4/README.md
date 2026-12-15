# Chest Log (Fabric, Minecraft 26.4)

Neben jedem Truhen-/Fass-GUI erscheint ein **Log**-Button. Klick -> Vanilla-Buch mit den
letzten 10 Entnahmen aus genau dieser Truhe (Spieler, Datum, Item, Anzahl).

## Installation
Die Datei `chestlog-1.1.0.jar` in den `mods`-Ordner legen, zusammen mit Fabric API für 26.4.
Auf Servern muss die Mod auf **Server und Client** liegen. Java 25 wird benötigt.

Das Protokoll wird in `chestlog-data.json` im Server-Ordner gespeichert (beim Beenden und
alle 5 Minuten).

## Bauen (GitHub)
Projekt in ein GitHub-Repo hochladen (inkl. Ordner `.github`) -> Tab "Actions" -> Workflow
"build" -> fertige JAR unter "Artifacts" herunterladen.

## Bauen (lokal)
JDK 25 und Gradle 9.8: `gradle build`, die JAR liegt in `build/libs/`.

## Hinweis zu 26.4
Seit Minecraft 26.1 ist das Spiel unobfuskiert (Mojang-Namen statt Yarn). Der Code nutzt
deshalb die offiziellen Klassennamen (`net.minecraft.world.inventory.ChestMenu` usw.).
