# Portierungsstand: Immersive Railroading für Fabric 1.21.1

Stand: 31.12.2026, Branch `fabric/1.21.1-port`, Quellcode unter [`/fabric/`](fabric/). Das Forge-Projekt im Hauptordner ist unverändert.

## Statusstufen

Noch nicht untersucht → Analysiert → In Entwicklung → Teilweise implementiert → Implementiert → Build erfolgreich → Im Spiel getestet → [x] Vollständig abgeschlossen

„Im Spiel getestet“ heißt: Das Verhalten wurde in einem laufenden Minecraft geprüft, entweder
- **S**: automatischer Spieltest auf einem echten Minecraft-Server ohne Client (`gradlew runGametest`) oder
- **C**: automatischer Durchlauf in einem echten Client mit Einzelspielerwelt (`gradlew runClientTest`), dessen Bildschirmfotos angesehen wurden.

Niemand hat bisher von Hand gespielt. Deshalb ist noch kein System als „Vollständig abgeschlossen“ eingestuft.

## Ausgangsbasis

| Quelle | Verwendung |
|---|---|
| `Jeronimo97/ImmersiveRailroading`, Branch `lua-steam` (0c438176) | Basis des Spielcodes und der Assets |
| Universal Mod Core für 1.21.1 (NeoForge) | Basis der Plattformschicht `cam72cam.mod`, auf Fabric umgeschrieben |
| Track API | mitgeliefert unter `trackapi` |
| IR Integration | ComputerCraft-Anbindung unter `immersiverailroading/thirdparty` |

Untersuchte Entwicklungszweige:

| Zweig | Ergebnis |
|---|---|
| `lua-steam` | Vollständig übernommen, dient als Basis |
| `feat/braking-sim` | In der Basis enthalten. Die übrigen Unterschiede sind ältere Fassungen derselben Stellen |
| `feat/steam-physics` | In der Basis enthalten |
| `feat/turntable-track` | In der Basis enthalten |
| `feat/steam-engine-gui` | Nicht übernommen. Der Zweig besteht aus einem Versuch („test: gui with background image“) mit fest eingetragenen Positionen für ein Hintergrundbild; das bisherige Menü bleibt |

## Übersicht

| System | Status | Geprüft |
|---|---|---|
| Gradle-Projekt, Start von Client und Server | Im Spiel getestet | S, C |
| Gleise (alle Typen) | Im Spiel getestet | S, C |
| Weichen, Drehscheibe, Schiebebühne | Im Spiel getestet | S |
| Fahrzeuge: aufstellen, speichern, darstellen | Im Spiel getestet | S, C |
| Fahrphysik, Kuppeln | Im Spiel getestet (Grundfunktionen) | S, C |
| Dampflokomotiven | Im Spiel getestet (nur Kessel) | S |
| Diesellokomotiven | Im Spiel getestet (Grundfunktionen) | S, C |
| Elektrische Antriebe | Build erfolgreich | – |
| Führerstand und Bedienung | Teilweise im Spiel getestet | C |
| Modelle, Rendering, Rauch | Im Spiel getestet (ohne Shader) | C |
| Menüs und Inventare | Im Spiel getestet (Öffnen und Darstellung) | C |
| Maschinen (Multiblöcke) | Im Spiel getestet (Bau, Plattenwalze) | S, C |
| Netzwerk | Im Spiel getestet (ein Spieler) | C |
| Dedicated Server mit mehreren Spielern | Build erfolgreich | – |
| Lua | Im Spiel getestet (Grundfunktionen) | S |
| Ton | Im Spiel getestet (Abspielen, nicht Klang) | C |
| Konfiguration und Rechte | Build erfolgreich, Menü öffnet sich | C |
| ComputerCraft, Iris, LambDynamicLights | Build erfolgreich | – |

## Systeme im Einzelnen

Pfade beziehen sich auf `src/main/java/cam72cam/immersiverailroading/` im Original und denselben Pfad unter `fabric/`. `mod/` steht für `fabric/src/main/java/cam72cam/mod/`.

### Plattformschicht (Universal Mod Core)
- **Status:** Im Spiel getestet
- **Original:** eigenständige Bibliothek, die Minecraft und Forge/NeoForge kapselt.
- **Fabric:** im Port enthalten, `mod/`. Start über `mod/platform/UMCFabric`, `UMCFabricClient`, `UMCFabricServer`. Fehlende Forge-Ereignisse kommen aus der Fabric API oder aus `mod/mixin/fabric`.
- **Unterschiede:** Gegenstände, Flüssigkeiten und Energie werden anderen Mods über die Fabric Transfer API und Team Reborn Energy angeboten (`mod/platform/transfer`). Startdaten von Entitäten werden in Paketreihenfolge gelesen (`MixinClientPacketListener`). Erzeugte Daten zählen als bekanntes Datenpaket, damit Welten nicht als „experimentell“ gelten.
- **Fehlt:** Austausch mit Leitungen und Behältern anderer Mods ist ungetestet.
- **Tests:** S, C

### Gleissystem
- **Status:** Im Spiel getestet
- **Original:** `track/`, `tile/TileRail*.java`, `blocks/`, `items/ItemTrackBlueprint.java`, `util/RailInfo.java`, `util/TrackSnapUtil.java`
- **Fabric:** unveränderte Berechnung, neue Block- und Item-Anbindung.
- **Unterschiede:** Bahnübergänge ohne angrenzendes Gleis ersetzten im Original den Bodenblock. Sie liegen jetzt auf dem Boden (`TrackSnapUtil`).
- **Tests:** S: alle Gleistypen legen, abbauen, speichern und laden. C: Darstellung aller Typen, Gleismenü, Vorschau des Bauplans.
- **Bekannte Auffälligkeit:** Schienen und Schwellen wirken recht dunkel. Noch nicht mit dem Original verglichen.
- **Offen:** Gleiserweiterungen (Detektor, Loksteuerung, Be- und Entladen) haben keinen eigenen Test.

### Weichen, Drehscheibe, Schiebebühne
- **Status:** Im Spiel getestet
- **Original:** `track/BuilderSwitch.java`, `BuilderTurnTable.java`, `BuilderTransferTable.java`, `util/SwitchUtil.java`
- **Tests:** S: Weiche umstellen, Fahrzeug folgt beiden Richtungen; Drehscheibe und Schiebebühne bewegen sich.
- **Offen:** Drehen und Verschieben mit einem Fahrzeug darauf, Steuerung über Redstone.

### Fahrzeuge
- **Status:** Im Spiel getestet
- **Original:** `entity/`, `registry/`, `items/ItemRollingStock*.java`, Definitionen in den Assets
- **Tests:** S: jedes mitgelieferte Fahrzeug lässt sich aufstellen; Position, Fracht und Tankinhalt überstehen Speichern und Laden. C: fünf Fahrzeuge dargestellt, Mitfahren, Welt neu geladen.
- **Offen:** Zusammenbau aus Einzelteilen, Umlackieren (nur das Menü ist geprüft), Handwagen.

### Fahrphysik und Kuppeln
- **Status:** Im Spiel getestet (Grundfunktionen)
- **Original:** `entity/physics/`, `physics/`, `entity/EntityCoupleableRollingStock.java`
- **Fabric:** Berechnung unverändert, ausschließlich auf dem Server.
- **Tests:** S: Diesellok fährt, stehende Fahrzeuge bleiben stehen, Lok kuppelt an einen Wagen und schiebt ihn. C: Lok fährt gut 20 m, Client und Server zeigen dieselbe Position (Abweichung unter 0,5 m während der Fahrt).
- **Offen:** Steigungen, lange Züge, Bremswege, Zusammenstöße.

### Dampflokomotiven
- **Status:** Teilweise im Spiel getestet
- **Original:** `entity/LocomotiveSteam.java`, `registry/LocomotiveSteamDefinition.java`, `gui/container/SteamLocomotiveContainer.java`
- **Tests:** S: Kessel heizt mit Brennstoff auf und baut Druck auf. C: Darstellung, Führerstand, Inventar.
- **Offen:** Fahren unter Dampf, Kesselexplosion, Zylinderhähne, Wasser aus dem Tender.
- **Bekannte Auffälligkeit:** Bei kleinen Fenstern ragt das Inventar über den Rand.

### Diesel- und Elektrolokomotiven
- **Status:** Diesel im Spiel getestet, elektrische Antriebe nur Build erfolgreich
- **Original:** `entity/LocomotiveDiesel.java`, `registry/LocomotiveDieselDefinition.java`
- **Tests:** S, C: Motor starten, Leistung erhöhen, fahren, Rauch, Hupe, Motorton.
- **Offen:** Verbrauch und Überhitzung über längere Zeit, Mehrfachtraktion, elektrische Antriebe.

### Führerstand und Bedienung
- **Status:** Teilweise im Spiel getestet
- **Original:** `library/KeyTypes.java`, `model/part/Control.java`, `entity/ClientPartDragging.java`, `gui/overlay/`
- **Fabric:** Tasten werden direkt abgefragt (`mod/input/Keyboard`), weil mehrere Funktionen dieselbe Taste nutzen dürfen.
- **Tests:** C: Anzeigen im Führerstand; Motor, Fahrregler und Hupe über die Netzwerkpakete der Tasten.
- **Offen:** echte Tastendrücke, Hebel mit der Maus ziehen, Fernbedienungen.

### Rendering
- **Status:** Im Spiel getestet
- **Original:** `model/`, `render/`; OBJ-Modelle über `mod/model/obj`
- **Tests:** C: Fahrzeuge innen und außen, Gleise, Maschinen, Rauch, Gegenstände in Hand und Menü.
- **Offen:** Shader mit Iris, Lichter bei Nacht, Leistung mit vielen Fahrzeugen.

### Menüs und Inventare
- **Status:** Im Spiel getestet
- **Original:** `gui/`
- **Fabric:** `mod/gui`, Behälter über `ExtendedScreenHandlerFactory`.
- **Unterschiede:** Das Pinsel-Menü schließt sich, wenn kein Fahrzeug anvisiert ist. Im Original führte das zu einem Nullzugriff.
- **Tests:** C: Gleise, Gleistauscher, Pinsel, Einstellungen, Gießerei, Plattenwalze, Dampfhammer, Inventare von Diesellok, Güterwagen, Dampflok und Tender, fünf Kreativ-Tabs.
- **Offen:** Bedienung mit der Maus, Gegenstände verschieben.

### Maschinen
- **Status:** Im Spiel getestet
- **Original:** `multiblock/`, `tile/TileMultiblock.java`
- **Tests:** S: alle fünf Maschinen lassen sich bauen, die Plattenwalze fertigt Platten. C: Darstellung und Menüs.
- **Offen:** Fertigung in Gießerei, Dampfhammer, Schienen- und Kesselwalze.

### Netzwerk und Mehrspieler
- **Status:** Im Spiel getestet mit einem Spieler
- **Original:** `net/`; **Fabric:** `mod/net`, `mod/platform/SpawnDataPayload`
- **Tests:** C: Positionen, Fahrzeugdaten, Tastenpakete zwischen integriertem Server und Client.
- **Offen:** eigenständiger Server mit mehreren Spielern.

### Lua
- **Status:** Im Spiel getestet (Grundfunktionen)
- **Original:** `script/`, Beispiele und Beschreibung in `lua-api/`
- **Fabric:** LuaJ 3.0.1 (JSE) statt der vom Original gebündelten Variante; fehlende Textfunktionen in `script/JseStringLib.java`. Das ältere Paket `lua/` ist durch `script/` ersetzt und entfällt.
- **Tests:** S: ein Skript steuert ein Fahrzeug.
- **Offen:** Textfelder, eigene Klänge, Ereignisse, Weltzugriff.

### Ton
- **Status:** Teilweise im Spiel getestet
- **Original:** `sound/`, `ConfigSound.java`; **Fabric:** `mod/sound`
- **Tests:** C: Motor, Hupe und Räder werden abgespielt.
- **Offen:** Klang, Lautstärke und Entfernung wurden nicht angehört.

### Optionale Integrationen
- **Status:** Build erfolgreich, ungetestet. Keine davon ist zum Spielen nötig.
- **CC:Tweaked:** Detektor- und Loksteuerungs-Gleis als Peripheriegerät (`thirdparty/ComputerCraft.java`)
- **Iris:** Materialtexturen und Shaderbehandlung (`mod/mixin/feat/iris_pbr`)
- **LambDynamicLights:** Fahrzeuglichter (`mod/render/Light.java`)
- **Rechte-Mods:** über die Fabric Permissions API
- **Nicht enthalten:** Immersive Engineering und OpenComputers; für sie gibt es keine Fabric-Fassung für 1.21.1.

## Tests ausführen

```
cd fabric
gradlew runGametest      # Spieltests auf einem Server
gradlew runClientTest    # Durchlauf im Client, Bilder in run/clienttest/screenshots
```

Letztes Ergebnis: beide ohne Fehler (31.12.2026).

## Meldungen im Log ohne Folgen

- `No data fixer registered`
- fehlende Blockmodelle für `block_rail` und `block_rail_gag` (Gleise werden eigens gezeichnet)
- fehlende Marker (Tags) aus Mods, die nicht installiert sind
- `Iris`-Klassen nicht gefunden, wenn Iris fehlt

## Nächste Schritte

1. Integrationen mit den echten Mods starten
2. Dedicated Server mit mehreren Spielern
3. Verteilbare JAR in einer Umgebung ohne Entwicklungswerkzeuge starten
4. Offene Punkte der einzelnen Systeme testen
