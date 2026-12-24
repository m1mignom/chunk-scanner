# Chunk Scanner (Minecraft 26.1 – Fabric)

Eine leichte Client-Mod für **Minecraft 26.1**, mit der du umliegende Chunks nach bestimmten Erzen und Blöcken durchsuchen und diese farbig durch Wände markieren kannst.

## Funktionen
* **Chunk-Scan auf Knopfdruck (`X`):** Durchsucht die geladenen Chunks im eingestellten Radius (0 bis 20 Chunks) ohne Lag im Hintergrund.
* **Temporäre Datenverarbeitung:** Speichert die Treffer kurz in einer temporären Datei, liest sie aus und löscht die Datei direkt danach automatisch.
* **Farbige 3D-Markierungen:** Hebt alle gefundenen Blöcke durch Wände hindurch hervor (erneutes Drücken von `X` blendet die Markierungen wieder aus).
* **ModMenu-Integration:** Grafische Block-Auswahl mit Suchleiste, Block-Icons, Farbwähler und Chunk-Radius-Einstellung.

## Voraussetzungen
* **Minecraft:** 26.1 (Fabric Loader)
* **Benötigte Mods:** Fabric API, ModMenu, Cloth Config API

## Installation
1. Lade die aktuelle `.jar`-Datei aus den **GitHub Actions** (oder **Releases**) herunter.
2. Lege die Datei zusammen mit **Fabric API**, **ModMenu** und **Cloth Config** in deinen `.minecraft/mods`-Ordner.
3. Starte Minecraft und stelle deine gesuchten Blöcke sowie den Chunk-Radius über **Mods → Chunk Scanner** ein.
