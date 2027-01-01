# Aufbau des Fabric-Ports

| Ordner | Inhalt |
|---|---|
| `src/` | Forge-Original. Dient als Vorlage und wird nicht geändert |
| `fabric/common/src/main` | Spielcode, Modelle, Klänge und Texte von Immersive Railroading, für alle Versionen gleich |
| `fabric/src/main/java/cam72cam/mod` | Plattformschicht nach Universal Mod Core. Nur sie spricht mit Minecraft und Fabric |
| `fabric/src/since*` | Dateien, die erst ab einer bestimmten Minecraft-Version gebraucht werden |
| `fabric/legacy` | Eigenes Projekt für 1.12.2 mit Legacy Fabric und Yarn-Namen. Klassen ohne Bezug zu Minecraft kommen aus `fabric/src` |
| `fabric/src/gametest`, `fabric/legacy/src/gametest` | Tests im laufenden Spiel |
| `fabric/common/src/test` | Rechentests ohne Spiel |
| `fabric/tools`, `.github/workflows` | Versionen, JAR-Prüfung, Abgleich mit Forge, Bauabläufe, siehe [`CI_CD.md`](CI_CD.md) |

## Versionen
Eine Quelle für alle Versionen ab 1.14.4. Unterschiede stehen als Stonecutter-Kommentare im Code (`//? if >=1.21.4 {`), gespeichert wird die Fassung für 1.21.1. Ziele und Abhängigkeiten stehen in `fabric/version-matrix.json`, jede Version bekommt ihre eigene JAR.

## Bewegung im Fahrzeug
1. Der Client liest die Tasten und bewegt den eigenen Spieler sofort (`RiderMovement`).
2. `EntityRidableRollingStock.movePassenger` rechnet die neue Stelle über `EntityRollingStockDefinition.walk` aus: Türen, dann Rand des Bodens, dann Höhe.
3. Der Server geht dieselben Schritte und schickt nur bei einer Abweichung eine Korrektur.
4. `onPassengerMoved` entscheidet auf dem Server über Wagenwechsel und Aussteigen.

Gespeichert wird die Stelle relativ zum Boden des Fahrzeugs. Gier-, Nick- und Rollwinkel kommen erst beim Anzeigen dazu, deshalb geht der Boden in Kurven und Steigungen mit. Der sichtbare Aufbau des Modells hat mit der Begehbarkeit nichts zu tun.

## Regeln
- Die Forge-Version ist die Vorlage für das Verhalten. Abweichungen gehören in [`FEATURE_PARITY_MATRIX.md`](FEATURE_PARITY_MATRIX.md).
- Anbindungen an andere Mods sind freiwillig und dürfen den Start nicht verhindern.
- Neue Forge-Änderungen werden geprüft und dann von Hand übernommen, siehe [`UPSTREAM_SYNC.md`](UPSTREAM_SYNC.md).
