# Immersive Railroading – Fabric 1.21.1

## Voraussetzungen

| | Version |
|---|---|
| Minecraft Java Edition | 1.21.1 |
| Java | 21 |
| Fabric Loader | ab 0.16.10 |
| Fabric API | ab 0.116.0 für 1.21.1 |

Alles Weitere steckt in der JAR: Universal Mod Core, Track API, LuaJ, Team Reborn Energy und Fabric Permissions API. Universal Mod Core und Track API dürfen nicht zusätzlich installiert werden.

Optional: CC:Tweaked, Iris (mit Sodium), LambDynamicLights.

## Installieren

1. Fabric Loader für Minecraft 1.21.1 installieren.
2. Fabric API und `ImmersiveRailroading-1.21.1-fabric-<Version>.jar` in den Ordner `mods` legen.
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

JDK 21 wird benötigt. Unter Linux und macOS `./gradlew` statt `gradlew` verwenden.

```
cd fabric
gradlew build
```

Die fertige Datei liegt danach in `build/libs/` (die ohne `-sources` im Namen).

| Befehl | Zweck |
|---|---|
| `gradlew runClient` | Spiel aus dem Quellcode starten |
| `gradlew runGametest` | automatische Spieltests auf einem Server |
| `gradlew runClientTest` | Durchlauf in einem echten Client mit Bildschirmfotos |
| `gradlew runGalleryTest` | Bilder aller Fahrzeuge, Lackierungen, Gleisstile und Gegenstände, mit `-Pgallery=class_38,br01` nur einzelne Fahrzeuge |
| `gradlew runHostTest` und gleichzeitig `gradlew runGuestTest` | Netzwerkspiel mit zwei Clients auf diesem Rechner |
| `gradlew runFinishedJar` | derselbe Durchlauf mit der fertigen JAR |
| `gradlew runFinishedServer`, dann `runGuestTest` und `runWatcherTest` | eigenständiger Server mit der fertigen JAR und zwei Clients. Nötig sind `eula.txt` und eine `server.properties` in `run/servertest` mit `server-port=25599`, `online-mode=false`, `server-ip=127.0.0.1` und `level-type=minecraft\:flat` |

Mit `-Pintegrations` starten `runGametest` und `runClientTest` zusammen mit CC:Tweaked, Iris, Sodium und LambDynamicLights.

## Aufbau

- `src/main/java/cam72cam/immersiverailroading`: der Mod selbst
- `src/main/java/cam72cam/mod`: Universal Mod Core, die Schicht zwischen Mod und Minecraft, für Fabric umgeschrieben
- `src/main/java/trackapi`: Track API
- `src/gametest`: Tests, nicht Teil der JAR

## Einschränkungen

Stand der einzelnen Systeme und offene Punkte: [`../PORTING_STATUS.md`](../PORTING_STATUS.md). Immersive Engineering und OpenComputers werden nicht unterstützt.

## Lizenz

Quellcode LGPL 2.1 (`LICENSE`), Modelle CC BY-NC-SA 4.0 (`MODEL_LICENSE`), Autoren in `AUTHORS`, Bibliotheken in `licenses/`.
