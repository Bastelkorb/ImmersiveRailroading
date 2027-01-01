# Offene Aufgaben des Fabric-Ports

Stand: 01.01.2027. Die Aufgaben stammen aus dem Vergleich in [`FEATURE_PARITY_MATRIX.md`](FEATURE_PARITY_MATRIX.md). Neue Aufgaben aus der Forge-Version kommen über [`UPSTREAM_SYNC.md`](UPSTREAM_SYNC.md) dazu. Die Liste ist nach Dringlichkeit sortiert, eine Nummer wird nie neu vergeben.

Pfade: `spiel/` steht für `fabric/common/src/main/java/cam72cam/immersiverailroading/`, `forge/` für `src/main/java/cam72cam/immersiverailroading/`, `res/` für `fabric/common/src/main/resources/assets/immersiverailroading/`, `tests/` für `fabric/src/gametest/java/cam72cam/immersiverailroading/gametest/`. Die Tests für 1.12.2 liegen getrennt unter `fabric/legacy/src/gametest`.

**Art der Übernahme:**
- **direkt**: Der Code der Forge-Version passt so, wie er ist.
- **Adapter**: Die Plattformschicht `fabric/src/main/java/cam72cam/mod` muss angepasst werden.
- **anders**: Der Port braucht eine eigene Lösung.
- **nicht relevant**: Für Fabric ohne Bedeutung.
- **blockiert**: Eine Voraussetzung fehlt.
- **Test**: Der Code ist da, der Nachweis im Spiel fehlt.

## In Arbeit

| Nr. | Aufgabe | Wo | Hängt ab von |
|---|---|---|---|
| T-01 | Bodensystem zurück auf das NavMesh der Forge-Version, dazu Türen, Wagenwechsel und Bewegung im fahrenden Zug | Hauptsitzung, Zweig `fabric/multiversion` | – |
| T-02 | Glas und durchscheinende Teile | Zweig `fabric/transparent-parts` | – |

**T-01:** `spiel/entity/EntityRidableRollingStock.java`, `spiel/registry/EntityRollingStockDefinition.java`, `spiel/util/floor/`. Die Bewegung im fahrenden Zug ist laut Auftrag in allen 13 Versionen mit `WalkScenario` geprüft. Nach dem Umbau muss `WalkScenario` erneut in allen Versionen bestehen.

**T-02:** Betrifft das Rendering der Modelle in `spiel/model/` und `fabric/src/main/java/cam72cam/mod/render/`. T-22 und T-23 bauen darauf auf.

## Priorität 1: Fehler und Sicherheit

### T-39 Lua-Skripte können Programme starten
- **Art:** anders. In `master` laufen Skripte ebenfalls mit der vollen Standardumgebung (`JsePlatform.standardGlobals()`).
- **Problem:** `LuaContext` ersetzt die Tabelle `os` durch eine harmlose Fassung, das Original bleibt aber über `require("os")` und `package.loaded.os` erreichbar, mit `execute` und `remove`. Auch `dofile` und `loadfile` sind vorhanden. Mit LuaJ 3.0.1 und denselben Bibliotheken außerhalb des Spiels nachgestellt. Ein fremdes Ressourcenpaket könnte so auf dem Server Programme ausführen.
- **Dateien:** `spiel/script/LuaContext.java` (`sandBoxedGlobals`).
- **Zu tun:** `package.loaded.os` ersetzen, `dofile` und `loadfile` entfernen, `require` auf die eigenen Module beschränken. In `tests/FeatureTests.java` prüfen, dass `require("os").execute` fehlt.

### T-04 `IR.setPerformance` rechnet falsch
- **Art:** anders, der Fehler stammt aus `lua-steam`.
- **Problem:** `getScriptedWatt` multipliziert die gesetzten Watt mit 100, die Lok wird hundertmal zu stark. `horsepower` wird gespeichert, aber nie benutzt. `tractive_effort_lbf` wird ohne Umrechnung als Newton verwendet, und `getPerformance` kennt dafür einen anderen Namen.
- **Dateien:** `spiel/registry/LocomotiveDefinition.java` (ab Zeile 141), `spiel/entity/Locomotive.java` (ab Zeile 903).
- **Zu tun:** Einheiten vereinheitlichen, beide Namen annehmen, in `tests/FeatureTests.java` setzen und wieder lesen.

### T-05 Dampfloks verbrauchen zu viel Dampf
- **Art:** anders, der Fehler stammt aus `lua-steam`.
- **Problem:** Das Inventar hat jetzt drei Sonderplätze (mit Sand) statt zwei. Die Berechnung des Dampfverbrauchs zieht weiter nur zwei ab und zählt den Sandplatz als Feuerplatz. Der berechnete Verbrauch ist bei 6 Brennstoffplätzen (Cooke Mogul) um ein Sechstel, bei 12 (K4) um ein Zwölftel zu hoch.
- **Dateien:** `spiel/entity/LocomotiveSteam.java` (Zeile 371, dazu die Schleifen ab Zeile 267 und 295), `spiel/model/part/SteamChimney.java` (Zeile 43, Rauchfarbe).
- **Zu tun:** Zahl der Sonderplätze als Konstante, an allen Stellen benutzen.

### T-06 Alte und neue Klänge der Dampflok gleichzeitig
- **Art:** direkt, aus `master` 3d09420a (#1690).
- **Problem:** Hat ein Fahrzeug Klänge nach dem neuen System (`sounds.file`), schaltet die Forge-Version Leerlauf, Auspuff, Druck und Zylinderhähne der alten Art ab. Im Port fehlt diese Abfrage bei Dampfloks, bei Dieselloks ist sie da.
- **Dateien:** `spiel/registry/LocomotiveSteamDefinition.java` (ab Zeile 76), Vorlage `forge/registry/LocomotiveSteamDefinition.java` (ab Zeile 71). Danach prüfen, dass die Nutzer der Klänge mit `null` umgehen.

### T-07 Anzeige der direkten Bremse bei Wagen
- **Art:** anders, die Abweichung stammt aus `lua-steam`.
- **Problem:** Die Standardanzeige für Wagen zeigt und verstellt nur noch die Handbremse. Acht mitgelieferte Wagen haben zusätzlich eine direkte Bremse (`independent_brake`), die in der Anzeige fehlt.
- **Dateien:** `res/gui/default/independent.caml` und `.json`, `spiel/registry/EntityRollingStockDefinition.java` (`getDefaultOverlay`).
- **Zu tun:** Beide Bremsen anzeigen oder je nach Ausstattung wählen. Im Client ansehen.

### T-08 Dämpfung der Klänge im Fahrzeug umgekehrt
- **Art:** anders, braucht eine Entscheidung.
- **Problem:** `sound_dampening_percentage = 0.9` bedeutet in `master` 90 % der Lautstärke, im Port 10 %. Pakete für die Forge-Version klingen dadurch anders. Der Port entspricht der Beschreibung in `base.caml`, `master` dem bisherigen Verhalten. Ohne eigene Angabe bleiben im Port 50 % statt 75 %.
- **Dateien:** `spiel/registry/EntityRollingStockDefinition.java` (Zeile 521), `res/rolling_stock/default/base.caml`.
- **Zu tun:** Empfehlung: Verhalten von `master` übernehmen, damit vorhandene Pakete gleich klingen, und die Beschreibung berichtigen.

### T-09 Gleise mit Bett schmelzen ständig „Schnee“
- **Art:** direkt, aus `master`.
- **Problem:** Die Forge-Version vergleicht mit `getMinSnowLayers()`, der Port mit 0. Gleise mit hohem Bett melden dadurch immer wieder Änderungen, obwohl sich nichts ändert. Das kostet Rechenzeit und Netzwerk.
- **Dateien:** `spiel/tile/TileRailBase.java` (Zeile 748), Vorlage `forge/tile/TileRailBase.java` (Zeile 634).

### T-40 Übrige Netzwerkpakete prüfen
- **Art:** anders. `master` prüft diese Pakete ebenso wenig.
- **Problem:** Bei der Arbeit an T-03 aufgefallen, nicht im Spiel nachgestellt. Auf dem Server fehlen Abfragen von Recht oder Entfernung oder der Schutz vor leeren Werten.
- **Dateien:** `ControlChangePacket` in `spiel/gui/overlay/GuiBuilder.java` (dort steht „TODO permissions!“), `DragPacket` in `spiel/entity/ClientPartDragging.java`, `PaintBrushPacket` in `spiel/items/ItemPaintBrush.java`, `spiel/net/ItemRailUpdatePacket.java`, `ItemTrackExchangerUpdatePacket.java`, `MultiblockSelectCraftPacket.java`.
- **Zu tun:** Wie bei T-03 mit `spiel/net/PacketChecks.java` prüfen, Tests mit `PacketCalls`.

### T-41 Verknüpfte und zugweite Textfelder speichern
- **Art:** anders, Textfelder gibt es in `master` nicht.
- **Problem:** Ist ein Textfeld auf „Global“ gestellt oder mit anderen verknüpft, ändert nur der Client die übrigen Felder. Der Server speichert allein das bearbeitete. Nach dem Neuladen stehen in den anderen vermutlich wieder die alten Texte (nach dem Code, nicht nachgestellt).
- **Dateien:** `spiel/textfield/library/TextFieldPacket.java`, `initTextField` in `spiel/entity/EntityScriptableRollingStock.java`.
- **Zu tun:** Auf dem Server dieselben Felder ändern. Vorher Kopien anlegen, weil sich Fahrzeuge einer Bauart die Felder der Definition teilen.

## Priorität 2: Abweichungen klären

### T-10 Fahrphysik mit `master` vergleichen
- **Art:** anders. Die Unterschiede sind in `lua-steam` gewollt.
- **Problem:** Gewicht, Leistung und Zugkraft wachsen im Port mit der dritten Potenz der Spurweite, in `master` linear. Reibwerte der Bremsen, Radschlupf, Wettereinfluss und Bremsdruck sind anders berechnet. Bei Normalspur-Modellen auf anderer Spurweite fährt derselbe Zug deutlich anders.
- **Dateien:** `spiel/entity/physics/SimulationState.java`, `Consist.java`, `spiel/registry/LocomotiveDefinition.java`, `spiel/library/PhysicalMaterials.java`, `spiel/entity/Locomotive.java`.
- **Zu tun:** Bremsweg, Beschleunigung und Höchstgeschwindigkeit für drei Züge und zwei Spurweiten messen, Abweichungen beschreiben. Erst danach entscheiden, ob es eine Einstellung „wie Forge“ braucht. Hängt mit T-14 zusammen.

### T-11 Alte Einstellung der Bremse übernehmen
- **Art:** anders.
- **Problem:** `instantBrakePressure` heißt jetzt `brakeMode`. Wer seine Einstellungsdatei aus der Forge-Version mitbringt, verliert den Wert ohne Hinweis.
- **Dateien:** `spiel/Config.java`, `fabric/src/main/java/cam72cam/mod/config/`.
- **Zu tun:** `instantBrakePressure = true` beim Laden als `INSTANT` lesen oder die Änderung in `fabric/README.md` nennen.

### T-12 Detektor reagiert später
- **Art:** direkt.
- **Problem:** Der Port vergisst ein Fahrzeug über dem Gleis erst nach 10 Ticks, um Flackern bei Verzögerungen zu vermeiden. `master` prüft genau. Schnelle Schaltungen mit Redstone können dadurch anders laufen.
- **Dateien:** `spiel/tile/TileRailBase.java` (Zeile 790).
- **Zu tun:** Verzögerung messen. Bleibt es dabei, in der Beschreibung des Detektors nennen.

### T-13 `IR.getBoilerPressure()` ohne Einheit
- **Art:** anders, bewusste Abweichung.
- **Problem:** Skripte für `master` erwarten einen Druck in PSI und bekommen den Anteil von 0 bis 1.
- **Dateien:** `spiel/entity/LocomotiveSteam.java`, `fabric/lua-api/`.
- **Zu tun:** In `fabric/lua-api/README.md` deutlich beschreiben oder nach `master` ändern. Dann brechen Skripte für `lua-steam`.

## Priorität 3: Nachweis im Spiel fehlt

Der Code ist vorhanden. Es fehlen Spieltests oder ein Durchlauf von Hand. Art: **Test**.

| Nr. | Aufgabe | Dateien |
|---|---|---|
| T-14 | Steigungen, lange Züge, Zusammenstöße und Bremswege | `spiel/entity/physics/`, neu in `tests/PhysicsTests.java` |
| T-15 | Dampflok: Fahrt vom kalten Kessel an, Kohle aus dem Tender, Kesselexplosion, Zylinderhähne. Nach T-05 | `spiel/entity/LocomotiveSteam.java`, `tests/ProductionTests.java` |
| T-16 | Diesellok: Verbrauch, Überhitzung, Mehrfachtraktion, elektrische Antriebe | `spiel/entity/LocomotiveDiesel.java`, `tests/StockTests.java` |
| T-17 | Drehscheibe und Schiebebühne mit Fahrzeug darauf, Weichen und Drehscheibe über Redstone | `spiel/tile/TileRail.java`, `spiel/track/`, `tests/FeatureTests.java` |
| T-18 | Flüssigkeit in einen Wagen laden | `spiel/tile/TileRailBase.java`, `tests/AugmentTests.java` |
| T-19 | Fahrzeug aus Einzelteilen bauen, umlackieren, Handwagen fahren | `spiel/entity/EntityBuildableRollingStock.java`, `spiel/items/ItemPaintBrush.java`, `spiel/entity/HandCar.java` |
| T-20 | Ganze Züge als Gegenstand (`ItemMultipleUnit`). Mitgeliefert ist keiner, der Test braucht eine eigene Definition | `spiel/items/ItemMultipleUnit.java`, `spiel/registry/UnitDefinition.java` |
| T-21 | Echte Tastendrücke, Hebel mit der Maus, Funkfernsteuerung, Gegenstände in Menüs verschieben | `spiel/entity/ClientPartDragging.java`, `spiel/remote_control/`, `fabric/src/main/java/cam72cam/mod/input/` |
| T-22 | Iris mit Shaderpaket, Lichter bei Nacht, viele Fahrzeuge gleichzeitig. Nach T-02 | `fabric/src/main/java/cam72cam/mod/mixin/feat/iris_pbr`, `mod/render/Light.java` |
| T-23 | Ab 26.3 mit „verbesserter Transparenz“ werden durchscheinende Teile deckend gezeichnet. Art: Adapter. Nach T-02 | `fabric/src/since26.3/` |
| T-24 | Lua: Textfelder, eigene Klänge, Ereignisse, Zugriff auf die Welt | `spiel/script/`, `spiel/textfield/`, `tests/FeatureTests.java` |
| T-25 | Einstellungen und Rechte: Wirkung und Verbote prüfen. Mit T-03 | `spiel/Config*.java`, `spiel/library/Permissions.java` |
| T-26 | Klang, Lautstärke und Entfernung anhören. Nach T-06 und T-08 | `spiel/sound/`, `fabric/src/main/java/cam72cam/mod/sound/` |
| T-27 | Ereignisse an Computer von CC:Tweaked | `fabric/src/main/java/cam72cam/immersiverailroading/thirdparty/ComputerCraft.java` |
| T-28 | Leitungen und Behälter anderer Mods | `fabric/src/main/java/cam72cam/mod/platform/transfer/` |

## Priorität 4: Übersetzungen, Abläufe, Aufräumen

### T-29 Fehlende Übersetzungen
- **Art:** anders, eigene Texte nötig.
- **Problem:** Gegenüber `en_us` (429 Texte) fehlen: Deutsch 69, Französisch 95, Japanisch 93, Russisch 93, vereinfachtes Chinesisch 30, traditionelles Chinesisch 95. In `master` sind es 66, 73, 73, 73, 8 und 73 von 406. Der Text `chat.immersiverailroading:wireless.remotecontrol.nolink` fehlt in allen Sprachen.
- **Dateien:** `res/lang/*.lang`, `spiel/library/ChatText.java`. Deutsch zuerst.

### T-30 Täglichen Abgleich einschalten
- **Art:** nur Einstellungen, keine Forge-Änderung.
- **Problem:** Zeitpläne laufen nur vom Standardzweig `master`, dort fehlt der Ablauf. Issues sind im Repository abgeschaltet.
- **Zu tun:** Schritte stehen in [`CI_CD.md`](CI_CD.md) unter „Voraussetzungen“. Das entscheidet, wem das Repository gehört.

### T-31 Auch Universal Mod Core und IR Integration beobachten
- **Art:** Adapter.
- **Problem:** Plattformschicht und Anbindungen kommen aus zwei weiteren Repositorys (`TeamOpenIndustry/UniversalModCore` und `TeamOpenIndustry/ImmersiveRailroadingIntegration`). Fehlerkorrekturen dort bemerkt `upstream.py` nicht.
- **Zu tun:** `fabric/tools/upstream.py` und `fabric/upstream-sync.json` um weitere Repositorys erweitern. Vorher feststellen, von welchem Commit die Plattformschicht abstammt.

### T-32 Anleitungen zu nicht vorhandenen Anbindungen
- **Art:** anders.
- **Problem:** `res/wiki/en_us/open-computers.txt` beschreibt OpenComputers, das der Port nicht anbindet.
- **Zu tun:** Hinweis ergänzen oder Seite durch eine zu CC:Tweaked ersetzen.

## Erledigt

Die genannten Tests sind in allen 13 Versionen bestanden.

| Nr. | Aufgabe | Ergebnis | Nachweis |
|---|---|---|---|
| T-03 | Netzwerkpakete auf dem Server prüfen | `AugmentPacket`, `AugmentFilterChangePacket` und `TextFieldPacket` verlangen das Recht, höchstens 16 Blöcke Abstand und gültige Daten. Ein Skript muss der Server kennen, von einem Textfeld lässt sich nur ändern, was das Menü anbietet. Tasten ohne Fahrzeug werden übergangen, unlesbare Pakete verworfen. Übrige Pakete: T-40, T-41 | `AugmentTests.scriptPacketIsChecked`, `AugmentTests.filterPacketIsChecked`, `FeatureTests.textFieldPacketIsChecked`, `FeatureTests.keyPacketWithoutVehicleIsIgnored` |

## Blockiert oder nicht relevant

| Nr. | Thema | Einordnung | Grund |
|---|---|---|---|
| T-33 | Immersive Engineering: eigene Blöcke in Maschinen, Schwellen aus behandeltem Holz | blockiert | Auf Modrinth gibt es die Mod nur für Forge und NeoForge. Die Maschinen benutzen die vorgesehenen Ersatzblöcke |
| T-34 | OpenComputers: Geräte und Funkkarte | blockiert | Auf Modrinth nur für Forge bis 1.12.2. Die Funkkarte `ItemRadioCtrlCard` gibt es im Port, sie hat ohne OpenComputers keine Aufgabe |
| T-35 | 1.12.2 und 1.14.4: Flüssigkeiten und bei 1.12.2 Strom mit anderen Mods, bei 1.14.4 Rechte-Mods | blockiert | Dort fehlen gemeinsame Schnittstellen, siehe `SUPPORTED_VERSIONS.md` |
| T-36 | Railcraft und IGW-Mod (nur Forge 1.12.2) | nicht relevant | Anbindungen an Forge-Mods für 1.12.2 |
| T-37 | Wassertrog (`WATER_TROUGH`) | nicht relevant | Auch in der Forge-Version auskommentiert |
| T-38 | `feat/steam-engine-gui` | nicht relevant | Versuch mit fest eingetragenen Positionen |
