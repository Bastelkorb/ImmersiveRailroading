# Immersive Railroading – Fabric

## Voraussetzungen

Für jede Minecraft-Version gibt es eine eigene JAR, zum Beispiel `ImmersiveRailroading-Fabric-1.20.1.jar`. Welche Versionen unterstützt sind und welche Java-Version und Fabric API sie brauchen, steht in [`../SUPPORTED_VERSIONS.md`](../SUPPORTED_VERSIONS.md).

Alles Weitere steckt in der JAR: Universal Mod Core, Track API, LuaJ, Team Reborn Energy und Fabric Permissions API. Universal Mod Core und Track API dürfen nicht zusätzlich installiert werden.

Optional: CC:Tweaked, Iris (mit Sodium), LambDynamicLights.

## Installieren

1. Fabric Loader für die gewünschte Minecraft-Version installieren.
2. Fabric API und die JAR für dieselbe Minecraft-Version in den Ordner `mods` legen.
3. Auf einem Server gehören dieselben beiden Dateien in dessen Ordner `mods`. Alle Mitspieler brauchen dieselbe Fassung.

Die JAR ist rund 150 MB groß, weil alle Modelle und Klänge enthalten sind. Der erste Start dauert länger, da die Modelle vorbereitet werden.

## Erste Schritte im Kreativmodus

1. **Gleis legen:** Gleisbauplan (Track Blueprint) in die Hand nehmen, mit Rechtsklick in die Luft Länge, Form und Spurweite einstellen, dann auf den Boden klicken.
2. **Fahrzeug aufstellen:** Lok oder Wagen aus den Kreativ-Tabs wählen und auf das Gleis klicken. Das Gleis muss länger als das Fahrzeug sein.
3. **Einsteigen:** Rechtsklick auf das Fahrzeug. Ein weiterer Rechtsklick öffnet das Inventar. Mit der Schleichen-Taste aussteigen.
4. **Diesellok fahren:** Motor starten, Bremse lösen, Richtung wählen, Fahrregler öffnen.
5. **Dampflok fahren:** Wasser und Brennstoff einfüllen und warten, bis Druck aufgebaut ist.

**Treibstoff für Dieselloks:** Der Mod bringt keinen eigenen Dieseltreibstoff mit. Ohne eine Mod, die eine passende Flüssigkeit liefert, in `config/immersiverailroading.cfg` den Wert `FuelRequired` auf `false` setzen oder unter `dieselFuels` eine vorhandene Flüssigkeit eintragen.

### Tasten (änderbar unter Optionen → Steuerung)

| Funktion | Standardtaste |
|---|---|
| Fahrregler mehr / null / weniger | Ziffernblock 8 / 5 / 2 |
| Richtung vor / neutral / zurück | Ziffernblock 9 / 6 / 3 |
| Bremse anziehen / null / lösen | Ziffernblock 7 / 4 / 1 |
| Handbremse anziehen / null / lösen | Komma / Punkt / Minus |
| Motor an/aus | Ziffernblock + |
| Hupe, Pfeife | Ziffernblock Enter |
| Glocke | Ziffernblock − |
| Sanden | Ziffernblock Komma |
| Totmannschalter | Ziffernblock × |
| Einstellungen | Ziffernblock ÷ |

Die Einstellungen liegen in `config/immersiverailroading*.cfg`. Beschreibung und Beispiele für Lua-Skripte stehen in [`lua-api/`](lua-api/).

## Selbst bauen

Gradle läuft mit JDK 25. Die Java-Version des jeweiligen Spiels lädt Gradle bei Bedarf selbst. Unter Linux und macOS `./gradlew` statt `gradlew` verwenden. In den Beispielen steht `1.20.1` für die gewünschte Minecraft-Version.

```
cd fabric
gradlew :1.20.1:collectJar -Pmc=1.20.1
```

Die fertige Datei liegt danach in `build/libs/`. `-Pmc=…` lädt nur die genannten Versionen (mehrere mit Komma). Ohne die Angabe werden alle geladen, das dauert deutlich länger. `gradlew collectJar` baut alle.

| Befehl, jeweils mit `-Pmc=1.20.1` | Zweck |
|---|---|
| `gradlew :1.20.1:runClient` | Spiel aus dem Quellcode starten |
| `gradlew :1.20.1:runGametest` | automatische Spieltests auf einem Server |
| `gradlew :1.20.1:runClientTest` | Durchlauf in einem echten Client mit Bildschirmfotos |
| `gradlew :1.20.1:runGalleryTest` | Bilder aller Fahrzeuge, Lackierungen, Gleisstile und Gegenstände, mit `-Pgallery=class_38,br01` nur einzelne Fahrzeuge |
| `gradlew :1.20.1:runGlassTest` | Scheiben außen, innen und vor Wasser. In 1.14.4 bis 1.19.4 stattdessen `runFinishedJar -Pscenario=glass` |
| `gradlew :1.20.1:runWalkTest` | Laufen im Zug, Türen, Wagenwechsel, Steigung und Kurve |
| `gradlew :1.20.1:runHostTest` und gleichzeitig `runGuestTest` | Netzwerkspiel mit zwei Clients auf diesem Rechner |
| `gradlew :1.20.1:runFinishedJar` | derselbe Durchlauf mit der fertigen JAR |
| `gradlew :1.20.1:runFinishedServer`, dann `runGuestTest` und `runWatcherTest` | eigenständiger Server mit der fertigen JAR und zwei Clients. Nötig sind `eula.txt` und eine `server.properties` in `run/1.20.1/servertest` mit `online-mode=false`, `server-ip=127.0.0.1`, `level-type=minecraft\:flat` und dem `server-port` der Version (25700 plus ihre Stelle in der Projektliste) |

Mit `-Pintegrations` starten `runGametest` und `runClientTest` zusammen mit CC:Tweaked, Iris, Sodium und LambDynamicLights, soweit es sie für die Version gibt.

## Aufbau

- `common/src/main/java`: der Mod selbst und gemeinsame Hilfsklassen, für alle Versionen gleich
- `src/main/java/cam72cam/mod`: Universal Mod Core, die Schicht zwischen Mod und Minecraft, für Fabric umgeschrieben. Unterschiede zwischen den Versionen stehen als [Stonecutter](https://stonecutter.kikugie.dev/)-Bedingungen (`//? if >=1.20.5 {`) im Code
- `src/main/java/trackapi`: Track API
- `src/gametest`: Tests, nicht Teil der JAR
- `version-matrix.json`: alle Einstellungen und der Stand jeder Version
- `tools/versions.py`: Prüfung und Auswertung dieser Datei

Der Quellcode liegt immer im Stand für 1.21.1 im Repository. Die Abläufe auf GitHub beschreibt [`../CI_CD.md`](../CI_CD.md).

## Einschränkungen

Stand der einzelnen Systeme und offene Punkte: [`../PORTING_STATUS.md`](../PORTING_STATUS.md). Immersive Engineering und OpenComputers werden nicht unterstützt.

## Lizenz

Quellcode LGPL 2.1 (`LICENSE`), Modelle CC BY-NC-SA 4.0 (`MODEL_LICENSE`), Autoren in `AUTHORS`, Bibliotheken in `licenses/`.
