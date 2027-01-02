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

**T-01:** `spiel/entity/EntityRidableRollingStock.java`, `spiel/registry/EntityRollingStockDefinition.java`, `spiel/util/floor/`. Die Bewegung im fahrenden Zug ist laut Auftrag in allen 13 Versionen mit `WalkScenario` geprüft. Der Umbau ist fertig und besteht `WalkScenario` in allen 13 Versionen (01.01.2027).


## Priorität 1: Fehler und Sicherheit

### T-08 Dämpfung der Klänge im Fahrzeug umgekehrt
- **Art:** anders, braucht eine Entscheidung.
- **Problem:** `sound_dampening_percentage = 0.9` bedeutet in `master` 90 % der Lautstärke, im Port 10 %. Pakete für die Forge-Version klingen dadurch anders. Der Port entspricht der Beschreibung in `base.caml`, `master` dem bisherigen Verhalten. Ohne eigene Angabe bleiben im Port 50 % statt 75 %.
- **Dateien:** `spiel/registry/EntityRollingStockDefinition.java` (Zeile 521), `res/rolling_stock/default/base.caml`.
- **Zu tun:** Empfehlung: Verhalten von `master` übernehmen, damit vorhandene Pakete gleich klingen, und die Beschreibung berichtigen.

## Priorität 2: Abweichungen klären

### T-10 Fahrphysik mit `master` vergleichen
- **Art:** anders. Die Unterschiede sind in `lua-steam` gewollt.
- **Problem:** Gewicht, Leistung und Zugkraft wachsen im Port mit der dritten Potenz der Spurweite, in `master` linear. Reibwerte der Bremsen, Radschlupf, Wettereinfluss und Bremsdruck sind anders berechnet. Bei Normalspur-Modellen auf anderer Spurweite fährt derselbe Zug deutlich anders.
- **Dateien:** `spiel/entity/physics/SimulationState.java`, `Consist.java`, `spiel/registry/LocomotiveDefinition.java`, `spiel/library/PhysicalMaterials.java`, `spiel/entity/Locomotive.java`.
- **Zu tun:** Bremsweg, Beschleunigung und Höchstgeschwindigkeit für drei Züge und zwei Spurweiten messen, Abweichungen beschreiben. Erst danach entscheiden, ob es eine Einstellung „wie Forge“ braucht. Hängt mit T-14 zusammen.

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

### T-43 Ereignis `onKeyPress` bei Loks
- **Art:** anders, das Ereignis gibt es in `master` nicht.
- **Problem:** Skripte einer Lok erfahren nur von Tasten, mit denen die Lok selbst nichts anfängt. Regler, Richtungswender, Bremse, Glocke und Horn kommen nicht an, weil `Locomotive.handleKeyPress` sie vorher verarbeitet. Bei Wagen kommen sie an. In `lua-steam` ist es genauso, das Ereignis fehlt in `fabric/lua-api`.
- **Dateien:** `spiel/entity/Locomotive.java`, `handleKeyPress` in `spiel/entity/EntityScriptableRollingStock.java`.
- **Zu tun:** Entscheiden, ob Skripte alle Tasten erfahren sollen, und das Ereignis beschreiben.

### T-45 Sand wird nie verbraucht
- **Art:** direkt, in allen Zweigen der Forge-Version genauso. **Entschieden am 02.01.2027:** bleibt vorerst genau wie in der Forge-Version.
- **Problem:** Der Verbrauch steht im Zweig des Clients. Die Lok verliert deshalb auf dem Server nie Sand, und Sanden wirkt auch ohne Sand.
- **Nur gelesen, nicht im Spiel geprüft:** Bei Loks mit gekoppelter Zug- und dynamischer Bremse (`isLinkedBrakeDynamicBrake`) und Bremsstufen dürfte die Taste der Zugbremse die dynamische Bremse nicht mitbewegen, weil die Sperrzeit schon gesetzt ist.
- **Dateien:** `spiel/entity/Locomotive.java`, `spiel/entity/LocomotiveDiesel.java`.
- **Zu tun:** Vorerst nichts am Sand ändern. Nur auf neuen Wunsch: Verbrauch auf den Server verlegen und Sanden nur mit Sand erlauben, sobald `FuelRequired` gilt.

## Priorität 3: Nachweis im Spiel fehlt

Der Code ist vorhanden. Es fehlen Spieltests oder ein Durchlauf von Hand. Art: **Test**.

| Nr. | Aufgabe | Dateien |
|---|---|---|
| T-21 | Rest: Anzeige der direkten Bremse bei Wagen mit der Maus verstellen, Menüs von Pinsel, Gießerei und Plattenwalze bedienen (sie öffnen sich, geklickt wurde darin noch nicht). Alles andere ist geprüft (`InputScenario`, `MenuScenario`, `ToolMenuScenario`, `MenuTests`) | `spiel/gui/`, `fabric/src/main/java/cam72cam/mod/gui/` |
| T-22 | Verbreitete Shaderpakete, Relief- und Glanzkarten mit Iris, viele Fahrzeuge gleichzeitig. Fenster, Schatten und Gleise mit eigenem Shaderpaket sind geprüft (`runShaderTest`) | `fabric/src/main/java/cam72cam/mod/mixin/feat/iris_pbr`, `mod/render/Light.java` |
| T-26 | Klang, Lautstärke und Entfernung anhören. Nach T-06 und T-08 | `spiel/sound/`, `fabric/src/main/java/cam72cam/mod/sound/` |
| T-28 | Leitungen und Behälter mit echten anderen Mods (Flüssigkeiten gegen die Schnittstelle sind ab 1.17.1 getestet) | `fabric/src/main/java/cam72cam/mod/platform/transfer/` |
| T-44 | Übrige Einstellungen und das Zusammenspiel mit einer Rechte-Mod. Rest von T-25 | `spiel/Config*.java`, `fabric/src/main/java/cam72cam/mod/entity/Player.java` |

## Priorität 4: Übersetzungen, Abläufe, Aufräumen

### T-29 Fehlende Übersetzungen
- **Art:** anders, eigene Texte nötig.
- **Erledigt:** Deutsch ist vollständig, der Unit-Test `LanguageTest` achtet darauf. Der Text `chat.immersiverailroading:wireless.remotecontrol.nolink` steht jetzt in allen sieben Sprachen. Nur die deutschen und englischen Texte sind sprachlich geprüft.
- **Problem:** Gegenüber `en_us` (430 Texte) fehlen noch: Französisch 95, Japanisch 93, Russisch 93, vereinfachtes Chinesisch 30, traditionelles Chinesisch 95.
- **Dateien:** `res/lang/*.lang`.

### T-30 Täglichen Abgleich einschalten
- **Art:** nur Einstellungen, keine Forge-Änderung.
- **Problem:** Der Ablauf liegt seit dem 01.01.2027 auf `master` und läuft nach Zeitplan. Issues sind im Repository abgeschaltet, deshalb steht der Bericht bisher nur in der Zusammenfassung des Laufs.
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

Die genannten Unit-Tests und Spieltests sind in allen 13 Versionen bestanden, die zu T-14 bis T-20, T-24, T-25, T-40 und T-41 zuletzt am 01.01.2027.

| Nr. | Aufgabe | Ergebnis | Nachweis |
|---|---|---|---|
| T-27 | Ereignisse an Computer von CC:Tweaked | Computer erfahren jetzt auch, dass ein Zug das Gleis verlassen hat. Programme stellen Loks im Takt des Servers | `AugmentTests.computersRunPrograms` in den sieben Versionen mit CC:Tweaked |
| T-02 | Glas und durchscheinende Teile | `TransparentParts` zeichnet Gruppen mit `ALPHA` im Namen nach allem Deckenden, von hinten nach vorn. Test `runGlassTest` in allen 13 Versionen. Mit Iris ab 1.16.5 (T-22) | `GlassScenario` |
| T-23 | Verbesserte Transparenz ab 26.3 | Mit T-02 erledigt, `GlassScenario` misst sie in 26.3 und 26.4.1 | `GlassScenario` |
| T-42 | Geladenes Bauteil zeigte das ganze Fahrzeug | `CargoItems` zeichnet wieder nur die Gruppen des Bauteils. Der Fehler steckt seit cc332dcb auch in `master`. Im Spiel nicht angesehen | – |
| T-03 | Netzwerkpakete auf dem Server prüfen | `AugmentPacket`, `AugmentFilterChangePacket` und `TextFieldPacket` verlangen das Recht, höchstens 16 Blöcke Abstand und gültige Daten. Ein Skript muss der Server kennen, von einem Textfeld lässt sich nur ändern, was das Menü anbietet. Tasten ohne Fahrzeug werden übergangen, unlesbare Pakete verworfen. Übrige Pakete: T-40 | `AugmentTests.scriptPacketIsChecked`, `AugmentTests.filterPacketIsChecked`, `FeatureTests.textFieldPacketIsChecked`, `FeatureTests.keyPacketWithoutVehicleIsIgnored` |
| T-39 | Lua-Skripte können Programme starten | `require` kennt nur noch die eigenen Module des Skripts und die geladenen Bibliotheken. `os` enthält überall nur die Zeitfunktionen, `dofile`, `loadfile`, `package.loadlib` und `package.searchpath` fehlen | `FeatureTests.scriptsCanNotLeaveTheGame`, Unit-Test `LuaContextTest` |
| T-04 | `IR.setPerformance` rechnet falsch | Watt und PS setzen dieselbe Leistung, der letzte Wert gilt. Zugkraft geht als `traction` (Newton) und `tractive_effort_lbf`, Lesen und Schreiben kennen dieselben Namen | `FeatureTests.scriptsSetPerformance` |
| T-05 | Dampfloks verbrauchen zu viel Dampf | `LocomotiveSteam.SPECIAL_SLOTS` gilt für Verbrauch, Feuer, Nachschub aus dem Tender und Rauchfarbe | `FeatureTests.steamUseFitsTheFirebox` |
| T-06 | Alte und neue Klänge der Dampflok gleichzeitig | Abfrage aus `master` übernommen. `EntityRollingStock.createSound` gibt ohne Datei einen stummen Klang zurück, sonst wären Zylinder und Überdruckventil abgestürzt | `FeatureTests.ownSoundsReplaceSteamSounds`, angehört wurde nichts (T-26) |
| T-07 | Anzeige der direkten Bremse bei Wagen | Wagen mit beiden Bremsen zeigen links die Handbremse (orange), rechts die direkte Bremse, in der Mitte den Bremszylinder. Wagen nur mit Handbremse sehen aus wie bisher (`hand_brake.caml`) | `FeatureTests.overlayShowsTheBrakesOfCars`, Bilder aus dem Client in 1.21.1. Verstellen mit der Maus ungeprüft (T-21) |
| T-09 | Gleise mit Bett schmelzen ständig „Schnee“ | Grenze `getMinSnowLayers()` aus `master` übernommen. Betrifft nur Welten, in denen `snowMeltRate` nicht 0 ist | `TrackTests.onlySnowAboveTheBedMelts` |
| T-11 | Alte Einstellung der Bremse übernehmen | `Instant Brake Pressure=true` wird als `Brake Mode=INSTANT` gelesen, wenn `Brake Mode` in der Datei fehlt | Unit-Test `ConfigFileTest` |
| T-40 | Übrige Netzwerkpakete prüfen | Hebel, Anzeigen, Lackieren, Blaupause, Gleistauscher, Plattenwalze, Tasten und Sitzplatz prüfen Recht, Abstand und leere Werte, Gegenstände müssen in der Hand sein. Die Plattenwalze stellt nur noch her, was ihr Menü anbietet, vorher jeden Gegenstand. Die Funkfernsteuerung geht weiter aus jeder Entfernung, aber nur mit dem verknüpften Gerät in der Hand | `PacketTests.overlayPacketIsChecked`, `leverPacketIsChecked`, `seatPacketIsChecked`, `paintPacketIsChecked`, `itemPacketsAreChecked`, `machinePacketIsChecked`, `remoteControlNeedsItsItem` |
| T-41 | Verknüpfte und zugweite Textfelder speichern | Der Server ändert dieselben Felder wie der Client und speichert sie. Jedes Fahrzeug hat eigene Kopien. Einzeln aufgestellte Fahrzeuge bekamen die Felder ihrer Bauart gar nicht, jetzt schon. Die Liste schon vergebener Nummern (`def.inputs`) gilt nur bis zum Neustart | `TextFieldTests.linkedFieldsAreStored`, `globalFieldsAreStoredInTheTrain`, `everyVehicleHasItsOwnText` |
| T-14 | Steigungen, lange Züge, Zusammenstöße | Kein Fehler gefunden. Bremswege: `PhysicsTests` und T-10 | `MovementTests.locomotiveClimbs`, `longTrainStaysTogether` (16 Fahrzeuge), `carsCollide` |
| T-15 | Dampflok vom kalten Kessel an | Unter 0,5 bar war die Zugkraft keine Zahl (`NaN`), jetzt 0. Die Zylinder werden auch ohne Kesseldruck leer. Der Kessel der K4 explodiert mit 20 mB Wasser. Mit 50 mB und mit 20 % Füllung leert ihn vorher das Überdruckventil. Die Formel ist dieselbe wie in `master` | `EngineTests.steamLocomotiveStartsCold`, `steamRunsOut`, `tenderSuppliesCoal`, `boilerExplodes`, `cylinderCocksReleaseSteam` |
| T-16 | Diesellok: Verbrauch, Überhitzung, Mehrfachtraktion, Strom | Kein Fehler gefunden. Einen eigenen elektrischen Antrieb gibt es nicht, auch nicht in `master`, nur Strom für die Wagen | `EngineTests.dieselUsesFuel`, `dieselOverheats`, `multipleUnitsFollowTheFirst`, `locomotivePowersTheTrain` |
| T-17 | Drehscheibe und Schiebebühne mit Fahrzeug, Weichen über Redstone | Kein Fehler gefunden. Drehscheibe und Schiebebühne lassen sich auch in `master` nur mit dem Schraubenschlüssel bewegen, nicht über Redstone | `MovementTests.turntableTurnsStock`, `transferTableMovesStock`, `redstoneSetsSwitches` |
| T-18 | Flüssigkeit in einen Wagen laden | Kein Fehler gefunden | `MovementTests.waterIsLoaded` |
| T-19 | Fahrzeug aus Einzelteilen bauen, umlackieren, Handwagen | Aus einer Planke entstanden drei Holzteile, jetzt eines. Derselbe Fehler steckt in `master` | `BuildingTests.stockIsBuiltFromParts`, `stockIsBuiltFromMaterial`, `brushChangesItsMode`, `handCarNeedsAPassenger`, `PacketTests.paintPacketIsChecked` |
| T-20 | Ganze Züge als Gegenstand | Reicht das Gleis nicht, wird kein Fahrzeug aufgestellt. Vorher blieb der halbe Zug stehen und der Gegenstand erhalten. Umgedrehte Fahrzeuge standen im Fahrzeug davor. Die Beschreibung eines Zuges, dessen Paket fehlt, stürzt nicht mehr ab | `BuildingTests.unitItemPlacesTheTrain` |
| T-24 | Lua: Textfelder, Klänge, Ereignisse, Welt | `IR.getCoupled` stürzte ohne Nachbarn ab und gibt jetzt `nil` zurück. Statt `FRONT` oder `BACK` stand dort der übersetzte Text. `play()` startete eigene Klänge nicht. `IR.getTrainConsist` stand nur in der Beschreibung. Offen: T-43 | `ScriptTests.scriptsWriteTexts`, `scriptsPlaySounds` (nicht angehört, T-26), `scriptsReceiveEvents`, `scriptsRunEachTick`, `scriptsReadTheWorld` |
| T-25 | Einstellungen und Rechte | Der Schraubenschlüssel entfernte Erweiterungen nur beim Schleichen, sonst ging das Menü auf (Fehler aus `lua-steam`). Ohne das Recht `AUGMENT_TRACK` war die Erweiterung danach verloren, und Weichen ließen sich ohne `SWITCH_CONTROL` verriegeln. Diese beiden Fehler stecken auch in `master`. Der Befehl `reload` steht nur in der Hilfe, auch in `master` | `PermissionTests` (alle Tests), `PacketTests`, `EngineTests` (Treibstoff, Explosionen). Nicht jede Einstellung ist geprüft |

## Blockiert oder nicht relevant

| Nr. | Thema | Einordnung | Grund |
|---|---|---|---|
| T-33 | Immersive Engineering: eigene Blöcke in Maschinen, Schwellen aus behandeltem Holz | blockiert | Auf Modrinth gibt es die Mod nur für Forge und NeoForge. Die Maschinen benutzen die vorgesehenen Ersatzblöcke |
| T-34 | OpenComputers: Geräte und Funkkarte | blockiert | Auf Modrinth nur für Forge bis 1.12.2. Die Funkkarte `ItemRadioCtrlCard` gibt es im Port, sie hat ohne OpenComputers keine Aufgabe |
| T-35 | 1.12.2 und 1.14.4: Flüssigkeiten und bei 1.12.2 Strom mit anderen Mods, bei 1.14.4 Rechte-Mods | blockiert | Dort fehlen gemeinsame Schnittstellen, siehe `SUPPORTED_VERSIONS.md` |
| T-36 | Railcraft und IGW-Mod (nur Forge 1.12.2) | nicht relevant | Anbindungen an Forge-Mods für 1.12.2 |
| T-37 | Wassertrog (`WATER_TROUGH`) | nicht relevant | Auch in der Forge-Version auskommentiert |
| T-38 | `feat/steam-engine-gui` | nicht relevant | Versuch mit fest eingetragenen Positionen |
