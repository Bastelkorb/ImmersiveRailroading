# Vergleich der Forge-Version mit dem Fabric-Port

Stand: 01.01.2027. Verglichen wurden `upstream/master` (0cf88cce) und die Entwicklungszweige mit dem Port im Zweig `fabric/feature-parity` (3d84928e).

## Ergebnis

- Der Port beruht auf `lua-steam` (0c438176). Dieser Zweig enthält **alle** Commits von `master`, es fehlt keiner.
- Trotzdem gibt es Lücken: Beim Zusammenführen in `lua-steam` gingen einzelne Korrekturen aus `master` verloren, und `lua-steam` rechnet an mehreren Stellen bewusst anders.
- Alle 52 Fahrzeuge, Modelle, Texturen und Klänge aus `master` sind vorhanden. Die Ressourcen des Ports sind gleich denen von `lua-steam`.
- Der Port kann mehr als `master`: Textfelder, ganze Züge als Gegenstand, Lua-Gleis, Handbremse, Sanden, Kompressor und eine genauere Dampfphysik. Das meiste davon ist noch nicht im Spiel getestet.
- Die größte Lücke ist der Nachweis: Vieles ist vorhanden, aber nie in einem laufenden Spiel geprüft.

## So ist die Tabelle zu lesen

| Status | Bedeutung |
|---|---|
| Bereits vorhanden | Code ist im Port, Verhalten nach Vergleich des Codes gleich. Nicht eigens getestet |
| Teilweise portiert | Ein Teil fehlt oder verhält sich anders |
| Noch nicht portiert | Fehlt im Port |
| Fehlerhaft implementiert | Vorhanden, rechnet oder verhält sich falsch |
| Build erfolgreich | Wird gebaut, es gibt keinen Test im Spiel |
| Im Spiel getestet | Der genannte automatische Test ist in einem laufenden Minecraft bestanden |
| Vollständig abgeschlossen | Auch von Hand gespielt. Wird noch nicht vergeben, weil niemand von Hand gespielt hat |
| Technisch blockiert | Eine Voraussetzung fehlt |

- **Forge:** Pfade unter `src/main/java/cam72cam/immersiverailroading/`. **Fabric:** derselbe Pfad unter `fabric/common/src/main/java/cam72cam/immersiverailroading/`. „gleich“ heißt: gleicher Pfad. `mod/` steht für `fabric/src/main/java/cam72cam/mod/`, `assets/` für den Ordner `assets/immersiverailroading` der Ressourcen.
- **Nachweis:** Namen wie `TrackTests.turn` sind Spieltests in `fabric/src/gametest`. Die Tests der Klassen `PacketTests`, `TextFieldTests`, `MovementTests`, `EngineTests`, `BuildingTests`, `ScriptTests` und `PermissionTests` sind am 01.01.2027 in allen 13 Versionen bestanden. `ClientScenario`, `ServerScenario` und `WalkScenario` sind Durchläufe im echten Client, dahinter steht der Schritt. Für diesen Vergleich wurden keine Tests gestartet, die Ergebnisse stehen in [`PORTING_STATUS.md`](PORTING_STATUS.md) und [`SUPPORTED_VERSIONS.md`](SUPPORTED_VERSIONS.md).
- **Aufgabe:** Nummer in [`TASKS.md`](TASKS.md).

## Gleise

| Funktion | Forge | Fabric | Status | Nachweis | Aufgabe |
|---|---|---|---|---|---|
| Gerade, Kreuzung, Steigung, Kurve | `track/BuilderStraight.java`, `BuilderSlope.java`, `BuilderTurn.java` | gleich | Im Spiel getestet | `TrackTests.straight`, `crossing`, `slope`, `turn` | – |
| Kubische Parabel, freie Kurve | `track/BuilderCubicParabola.java`, `CubicCurve.java` | gleich, Länge von Kurventeilen berichtigt | Im Spiel getestet | `TrackTests.cubicParabola`, `custom`, Unit-Test `CubicCurveTest` | – |
| Weiche legen, umstellen, befahren | `track/BuilderSwitch.java`, `util/SwitchUtil.java` | gleich | Im Spiel getestet | `TrackTests.switches`, `FeatureTests.switchCanBeForced`, `switchLeadsToTheSide` | – |
| Weiche über Redstone | `util/SwitchUtil.java`, `tile/TileRail.java` | gleich | Im Spiel getestet | `MovementTests.redstoneSetsSwitches` | – |
| Drehscheibe, Schiebebühne | `track/BuilderTurnTable.java`, `BuilderTransferTable.java` | gleich, Grube und Bühne sind getrennte Modellteile | Im Spiel getestet | `TrackTests.turntable`, `transferTable`, `FeatureTests.tablesMove` | – |
| Drehen und Verschieben mit Fahrzeug, Steuerung über Redstone | `tile/TileRail.java`, `entity/physics/` | gleich | Im Spiel getestet | `MovementTests.turntableTurnsStock`, `transferTableMovesStock`. Über Redstone geht es in beiden nicht | – |
| Abbauen, Speichern, Laden | `tile/TileRailBase.java` | gleich | Im Spiel getestet | `TrackTests.breaksCompletely`, `survivesSaving` | – |
| Bahnübergang auf dem Boden | `util/TrackSnapUtil.java` | gleich, liegt jetzt auf dem Boden statt darin | Im Spiel getestet | `TrackTests.crossing` | – |
| Gleisbauplan mit Vorschau und Einrasten | `items/ItemTrackBlueprint.java`, `util/TrackSnapUtil.java`, `render/rail/` | gleich | Im Spiel getestet | `ClientScenario` (tracks) | – |
| Gleistauscher | `items/ItemTrackExchanger.java` | gleich | Im Spiel getestet | Menü: `ToolMenuScenario`, Tauschen mit und ohne Berechtigung: `PermissionTests` (`EXCHANGE_TRACK`) | – |
| Schnee auf Gleisen | `tile/TileRailBase.java` | gleich | Im Spiel getestet | `TrackTests.onlySnowAboveTheBedMelts` | – |
| Gleisstile und Betten | `registry/TrackDefinition.java`, `render/rail/` | gleich | Im Spiel getestet | `ClientScenario` (track styles), `FeatureTests.cutBlocksAreClosed` | – |

## Gleiserweiterungen

| Funktion | Forge | Fabric | Status | Nachweis | Aufgabe |
|---|---|---|---|---|---|
| Detektor | `tile/TileRailBase.java` | gleich, vergisst Fahrzeuge erst nach 10 Ticks | Im Spiel getestet | `AugmentTests.detectorGivesRedstone` | T-12 |
| Loksteuerung | `tile/TileRailBase.java`, `library/LocoControlMode.java` | gleich, zusätzlich Entgleisen | Im Spiel getestet | `AugmentTests.controlTrackSetsThrottle` | – |
| Gegenstände laden und entladen | `tile/TileRailBase.java` | gleich | Im Spiel getestet | `AugmentTests.itemsAreLoadedAndUnloaded` | – |
| Flüssigkeit entladen | `tile/TileRailBase.java` | gleich | Im Spiel getestet | `AugmentTests.waterIsUnloaded` | – |
| Flüssigkeit laden | `tile/TileRailBase.java` | gleich | Im Spiel getestet | `MovementTests.waterIsLoaded` | – |
| Kuppler, Türöffner, Gleisbremse | `tile/TileRailBase.java` | gleich | Im Spiel getestet | `AugmentTests.couplerTrackReleasesCouplers`, `actuatorOpensDoors`, `retarderBrakes` | – |
| Lua-Gleis | nicht in `master` | `registry/LuaAugmentDefinition.java`, `script/` | Im Spiel getestet | `AugmentTests.scriptControlsTrack` | – |
| Filter und Einstellungen der Erweiterungen | `gui/AugmentFilterGUI.java` | `gui/RailAugmentGUI.java`, alle Optionen vorhanden | Im Spiel getestet | Übernahme auf dem Server: `AugmentTests.filterPacketIsChecked`, Bedienung des Menüs für Detektor, Kupplung, Loksteuerung und Türen: `ToolMenuScenario` | – |
| Wassertrog | `tile/TileRailBase.java`, auskommentiert | ebenso | Bereits vorhanden | Auch in der Forge-Version ohne Funktion | T-37 |

## Fahrzeuge

| Funktion | Forge | Fabric | Status | Nachweis | Aufgabe |
|---|---|---|---|---|---|
| Alle mitgelieferten Fahrzeuge aufstellen | `assets/rolling_stock`, `items/ItemRollingStock.java` | gleich | Im Spiel getestet | `StockTests.allStockCanBePlaced`, `RegistryTests.definitionsAreLoaded` | – |
| Position, Fracht und Tank speichern | `entity/EntityRollingStock.java`, `Freight.java` | gleich | Im Spiel getestet | `StockTests.survivesSaving`, `FeatureTests.cargoSurvivesSaving` | – |
| Zusammenbau aus Einzelteilen | `entity/EntityBuildableRollingStock.java` | gleich | Im Spiel getestet | `BuildingTests.stockIsBuiltFromParts`, `stockIsBuiltFromMaterial` | – |
| Umlackieren | `items/ItemPaintBrush.java` | gleich, Menü stürzt ohne Fahrzeug nicht mehr ab | Im Spiel getestet | `BuildingTests.brushChangesItsMode`, `PacketTests.paintPacketIsChecked`, Menü: `ClientScenario` (other screens) | – |
| Handwagen | `entity/HandCar.java` | gleich | Im Spiel getestet | `BuildingTests.handCarNeedsAPassenger`, `StockTests.allStockCanBePlaced` | – |
| Ganze Züge als Gegenstand | nicht in `master` | `items/ItemMultipleUnit.java`, `registry/UnitDefinition.java` | Im Spiel getestet | `BuildingTests.unitItemPlacesTheTrain` | – |
| Fahrzeuge ferngesteuert geladen halten | `remote_control/` | gleich | Im Spiel getestet | `InputScenario` (remote control): 600 Blöcke entfernt und ohne `keepStockLoaded` bleibt die Lok geladen und bedienbar, ohne Fernsteuerung nicht | – |

## Lokomotiven und Physik

| Funktion | Forge | Fabric | Status | Nachweis | Aufgabe |
|---|---|---|---|---|---|
| Fahren, Rollen, Bremsen, Stehenbleiben | `entity/physics/` | gleich, andere Werte | Im Spiel getestet | `PhysicsTests.brakesStopTrains`, `carsRollDown`, `StockTests.staysWhereItIs`, Unit-Test `ConsistTest` | – |
| Gleiche Fahrwerte wie `master` | `registry/LocomotiveDefinition.java`, `library/PhysicalMaterials.java` | gleich; Skalierung mit Spurweite hoch 3, andere Reibwerte, anderer Radschlupf | Teilweise portiert | Codevergleich | T-10 |
| Steigungen, lange Züge, Zusammenstöße | `entity/physics/Simulation.java`, `Consist.java` | gleich | Im Spiel getestet | `MovementTests.locomotiveClimbs`, `longTrainStaysTogether`, `carsCollide` | – |
| Kuppeln | `entity/EntityCoupleableRollingStock.java` | gleich | Im Spiel getestet | `StockTests.locomotiveCouplesToCar` | – |
| Diesellok | `entity/LocomotiveDiesel.java` | gleich | Im Spiel getestet | `StockTests.dieselDrives`, `ClientScenario` (driving) | – |
| Verbrauch, Überhitzung, Mehrfachtraktion, elektrische Antriebe | `entity/LocomotiveDiesel.java` | gleich | Im Spiel getestet | `EngineTests.dieselUsesFuel`, `dieselOverheats`, `multipleUnitsFollowTheFirst`, `locomotivePowersTheTrain`. Einen elektrischen Antrieb gibt es in beiden nicht | – |
| Dampflok: aufheizen, fahren, Wasser aus dem Tender | `entity/LocomotiveSteam.java`, `Tender.java` | gleich | Im Spiel getestet | `FeatureTests.boilerHeatsUp`, `ProductionTests.steamLocomotiveDrives`, `tenderSuppliesLocomotive` | – |
| Dampfverbrauch | `entity/LocomotiveSteam.java`, 2 Sonderplätze | gleich, 3 Sonderplätze | Im Spiel getestet | `FeatureTests.steamUseFitsTheFirebox` | – |
| Kohle aus dem Tender, Kesselexplosion, Zylinderhähne | `entity/LocomotiveSteam.java` | gleich | Im Spiel getestet | `EngineTests.steamLocomotiveStartsCold`, `steamRunsOut`, `tenderSuppliesCoal`, `boilerExplodes`, `cylinderCocksReleaseSteam` | – |
| Brennstoffbehälter bleiben erhalten (#1710) | `util/BurnUtil.java` | gleich | Bereits vorhanden | Commit 027ec06e ist in der Basis, Aufruf `BurnUtil.consume` vorhanden | – |
| Entkuppeln im Rangiermodus | `entity/EntityCoupleableRollingStock.java` | gleich | Bereits vorhanden | Commit 353ebb01 ist in der Basis | – |
| Bremsart | `Config.java`: `instantBrakePressure` | `Config.java`: `brakeMode`, übernimmt die alte Einstellung | Bereits vorhanden | Unit-Test `ConfigFileTest` | – |
| Dynamische Bremse, Sanden, Totmannschalter | nur der Totmannschalter in `master` | `entity/Locomotive.java`, `LocomotiveDiesel.java` | Im Spiel getestet | `EngineTests`: `dynamicBrakeSlowsDown`, `sandHelpsTheWheels`, `deadMansSwitchStopsTheTrain` | T-45 |
| Handbremse, Hauptluftbehälter | nicht in `master` | `entity/Locomotive.java`, `EntityMoveableRollingStock.java` | Build erfolgreich | – | T-10, T-14 |
| Ruhige Bewegung beim Mitspieler | `entity/physics/chrono/` | gleich, Uhr gleichmäßiger | Im Spiel getestet | `ClientScenario` (sees movement), Unit-Test `ClientChronoStateTest` | – |

## Boden, Türen, Sitze

| Funktion | Forge | Fabric | Status | Nachweis | Aufgabe |
|---|---|---|---|---|---|
| Laufen im Wagen (NavMesh) | `util/floor/NavMesh.java` | gleich, die Wände aus der Modellgeometrie sind wieder entfernt | Im Spiel getestet | `StockTests.passengersStayInside`, `WalkScenario` in allen 13 Versionen | T-01 |
| Türen, Wechsel in den nächsten Wagen | `entity/EntityRidableRollingStock.java`, `model/part/Door.java` | gleich, Bewegung läuft zuerst beim Spieler und wird vom Server geprüft | Im Spiel getestet | `StockTests.openDoorsAreFree` (alle Fahrzeuge), `WalkScenario` (closed doors, next car, through the moving train) in allen 13 Versionen | T-01 |
| Bewegung im fahrenden Zug | `entity/EntityRidableRollingStock.java` | gleich, umgebaut | Im Spiel getestet | `WalkScenario` (stand while driving, walk while driving, hill and curve). **In Arbeit** | T-01 |
| Fahrgäste folgen Neigung und Steigung (#1729) | `entity/EntityRidableRollingStock.java` | gleich | Bereits vorhanden | Commit dc68d6d9 ist in der Basis | T-01 |
| Ein- und Aussteigen, Sitze | `model/part/Seat.java` | gleich | Im Spiel getestet | `StockTests.passengersStayInside`, `ClientScenario` (riding), `WalkScenario` (get off) | – |

## Darstellung

| Funktion | Forge | Fabric | Status | Nachweis | Aufgabe |
|---|---|---|---|---|---|
| Modelle, Texturen, Lackierungen | `model/`, `render/` | gleich, Zeichnen über `mod/render/` | Im Spiel getestet | `ClientScenario` (stock) und Bildergalerie aller 52 Fahrzeuge | – |
| Glas und durchscheinende Teile | `model/StockModel.java` (Stand f7d91a22, in `master` seit cc332dcb fehlerhaft) | `mod/render/common/TransparentParts.java`, `model/ModelState.java` | Funktional getestet | `GlassScenario` in allen 13 Versionen: außen, innen, schräg, vor Wasser, als Gegenstand | T-22 |
| Durchscheinende Teile ab 26.3 mit verbesserter Transparenz | – | `mod/render/common/TransparentParts.java` | Funktional getestet | `GlassScenario` in 26.3 und 26.4.1 | – |
| Räder, Gestänge, Steuerungen, Animationen | `model/part/`, `model/animation/` | gleich | Bereits vorhanden | Codevergleich, Bilder zeigen nur Standbilder | – |
| Scheinwerfer | `model/part/LightFlare.java` | gleich, Licht über `mod/render/Light.java` | Im Spiel getestet | `ClientScenario` (lights) mit LambDynamicLights | – |
| Shaderpakete mit Iris | Universal Mod Core | `mod/mixin/feat/iris_pbr`, `mod/render/opengl/IrisSupport` | Im Spiel getestet | `runShaderTest` mit eigenem Shaderpaket in 1.16.5 bis 26.4.1. Relief- und Glanzkarten ungeprüft | T-22 |
| Rauch und Dampf | `render/SmokeParticle.java`, `model/part/SteamChimney.java` | gleich | Im Spiel getestet | `ClientScenario` (driving), Diesel | – |
| Eigene Partikel, Feuer, Sand | nicht in `master` | `render/CustomParticle.java`, `model/part/CustomParticleEmitter.java` | Build erfolgreich | – | T-22 |
| Gegenstände in Hand und Menü | `render/item/` | gleich | Im Spiel getestet | `ClientScenario` (items, creative tabs) | – |

## Maschinen und Gegenstände

| Funktion | Forge | Fabric | Status | Nachweis | Aufgabe |
|---|---|---|---|---|---|
| Alle fünf Maschinen bauen und abbauen | `multiblock/`, `tile/TileMultiblock.java` | gleich | Im Spiel getestet | `FeatureTests.allMachinesCanBeBuilt` | – |
| Platten, Schienen, Kessel, Dampfhammer, Gießerei | `multiblock/` | gleich | Im Spiel getestet | `FeatureTests.plateRollerWorks`, `ProductionTests.railsAreRolled`, `boilersAreRolled`, `partsAreHammered`, `steelIsCast` | – |
| Rezepte und Gruppen gleicher Gegenstände | `items/`, `util/IRFuzzy.java` | gleich, angemeldet über `mod/item/` | Bereits vorhanden | Codevergleich; kein Test prüft jedes Rezept | – |
| Blöcke und Gegenstände angemeldet | `IRBlocks.java`, `IRItems.java` | gleich, zusätzlich Schreibmaschine und Züge | Im Spiel getestet | `RegistryTests.contentIsRegistered` (Blöcke), `ClientScenario` (creative tabs) | – |
| Funkfernsteuerung (#1687) | `items/ItemWirelessRemoteControl.java`, `remote_control/` | gleich. Nach einem Weltwechsel wird die Lok neu angemeldet, in Forge bleibt die Steuerung dann ohne Wirkung | Im Spiel getestet | `InputScenario` (remote control) | |

## Menüs und Anzeigen

| Funktion | Forge | Fabric | Status | Nachweis | Aufgabe |
|---|---|---|---|---|---|
| Menüs für Gleise, Pinsel, Maschinen | `gui/` | gleich | Im Spiel getestet | `ClientScenario` (screens, other screens), Bedienung des Gleismenüs: `MenuScenario` | T-21 |
| Inventare der Fahrzeuge | `gui/container/` | gleich, dritter Sonderplatz für Sand | Im Spiel getestet | `ClientScenario` (inventories), Gegenstände verschieben: `MenuTests` | – |
| Anzeigen im Führerstand | `gui/overlay/`, `assets/gui/default` | gleich, mehr Messwerte, Anordnung anders | Im Spiel getestet | `ClientScenario` (riding), Unit-Tests `OverlayValueTest`, `ClampModeTest` | – |
| Anzeige der direkten Bremse bei Wagen | `assets/gui/default/independent.caml` | gleich, dazu die Handbremse. Wagen nur mit Handbremse: `hand_brake.caml` | Im Spiel getestet | `FeatureTests.overlayShowsTheBrakesOfCars` | T-21 |
| Alte Namen der Manometer in Paketen | `library/ModelComponentType.java` | gleich, `BRAKE_PRESSURE_X` wird weiter erkannt | Bereits vorhanden | Codevergleich | – |
| Tasten | `library/KeyTypes.java` | gleich, Abfrage über `mod/input/Keyboard` | Im Spiel getestet | `InputScenario` (keys), Sand, Totmannschalter und dynamische Bremse in `EngineTests` | – |
| Hebel mit der Maus | `entity/ClientPartDragging.java` | gleich | Im Spiel getestet | `InputScenario` (levers): Ziehen und Mausrad | |
| Textfelder und Schreibmaschine | nicht in `master` | `textfield/`, `font/`, `gui/TextFieldGui.java` | Im Spiel getestet | Speichern, Verknüpfen und Kopieren: `TextFieldTests`. Bedienung des Menüs: `ToolMenuScenario` | – |

## Klang

| Funktion | Forge | Fabric | Status | Nachweis | Aufgabe |
|---|---|---|---|---|---|
| Motor, Hupe, Räder | `sound/`, `model/part/PartSound.java` | gleich | Im Spiel getestet | `ClientScenario` (controls), nur das Abspielen | T-26 |
| Neues Klangsystem bei Dampfloks (#1690) | `registry/LocomotiveSteamDefinition.java` | gleich | Im Spiel getestet | `FeatureTests.ownSoundsReplaceSteamSounds`, nicht angehört | T-26 |
| Neues Klangsystem bei Dieselloks | `registry/LocomotiveDieselDefinition.java` | gleich | Bereits vorhanden | Codevergleich | T-26 |
| Dämpfung im Fahrzeug | `registry/EntityRollingStockDefinition.java` | gleich, Wert umgekehrt gedeutet | Fehlerhaft implementiert | Codevergleich | T-08 |

## Lua

| Funktion | Forge | Fabric | Status | Nachweis | Aufgabe |
|---|---|---|---|---|---|
| Fahrzeuge steuern, beschriebene Namen (#1696) | `lua/`, `util/LuaSerialization.java` | `script/`, Schnittstelle nachgebildet | Im Spiel getestet | `FeatureTests.scriptsControlStock`, `documentedLuaWorks` | – |
| `IR.getBoilerPressure()` ohne Einheit | liefert PSI | `script/`, liefert Anteil 0 bis 1 | Teilweise portiert | `FeatureTests.documentedLuaWorks` prüft die Abweichung | T-13 |
| `IR.setPerformance` | nicht in dieser Form | `entity/Locomotive.java`, `registry/LocomotiveDefinition.java` | Im Spiel getestet | `FeatureTests.scriptsSetPerformance` | – |
| Absicherung gegen fremde Skripte | `entity/EntityScriptableRollingStock.java`, keine | `script/LuaContext.java`, nur eigene Module und harmlose Bibliotheken | Im Spiel getestet | `FeatureTests.scriptsCanNotLeaveTheGame`, Unit-Test `LuaContextTest` | – |
| Textfelder, Klänge, Ereignisse, Welt | `lua/EventModule.java`, `WorldModule.java` | `script/modules/`, `script/sound/` | Im Spiel getestet | `ScriptTests`, `FeatureTests.documentedLuaWorks`, nicht angehört | T-26 |

## Netzwerk, Einstellungen, Rechte

| Funktion | Forge | Fabric | Status | Nachweis | Aufgabe |
|---|---|---|---|---|---|
| Mehrspieler, eigener Server | `net/` | gleich, `mod/net` | Im Spiel getestet | `ClientScenario` (guest drives, sees movement), `ServerScenario` in allen 13 Versionen | – |
| Prüfung der Pakete auf dem Server | `gui/AugmentFilterGUI.java`, `net/KeyPressPacket.java`, ebenfalls lückenhaft | `tile/TileRailBase.java`, `textfield/library/TextFieldPacket.java`, `gui/RailAugmentGUI.java` | Im Spiel getestet | `AugmentTests.scriptPacketIsChecked`, `AugmentTests.filterPacketIsChecked`, `FeatureTests.textFieldPacketIsChecked`, `FeatureTests.keyPacketWithoutVehicleIsIgnored`, `PacketTests` | – |
| Einstellungen | `Config*.java` | gleich, mehr Werte, `mod/config/` | Teilweise portiert | Kosten der Gleise, Aufstellen, Treibstoff, Explosionen: `PermissionTests`, `EngineTests`. Viele Werte sind ungeprüft | T-44 |
| Rechte | `library/Permissions.java` | gleich, alle Abfragen aus `master` vorhanden | Im Spiel getestet | `PermissionTests`, `PacketTests` | – |
| Befehle `reload`, `debug`, `cargoFill` | `IRCommand.java` | gleich | Im Spiel getestet | `debug` und `cargoFill`: `PermissionTests.commandsWork`. `reload` steht in beiden nur in der Hilfe | – |

## Anbindungen an andere Mods

Die Anbindungen der Forge-Version liegen im eigenen Repository `TeamOpenIndustry/ImmersiveRailroadingIntegration`. Verglichen wurde mit dessen Zweigen `1.21.1-neoforge` (78a9fc8) und `1.12.2-forge` (b8c0399).

| Funktion | Forge | Fabric | Status | Nachweis | Aufgabe |
|---|---|---|---|---|---|
| Track API | `thirdparty/trackapi/` | `fabric/src/main/java/cam72cam/immersiverailroading/thirdparty/trackapi/` | Bereits vorhanden | Gleicher Code | – |
| CC:Tweaked | `thirdparty/ComputerCraft.java` | ebenso unter `fabric/src/main` | Im Spiel getestet | `AugmentTests.computersUseTracks` in Versionen, für die CC:Tweaked eingetragen ist | – |
| Ereignisse an Computer | `thirdparty/ComputerCraft.java` | ebenso | Im Spiel getestet | `AugmentTests.computersRunPrograms` mit echten Computern in 1.19.4, 1.20.1, 1.21.1, 1.21.4, 1.21.11, 26.3 und 26.4.1 | – |
| Immersive Engineering | `thirdparty/ImmersiveEngineering.java` | fehlt, Ersatzblöcke greifen | Technisch blockiert | Auf Modrinth nur für Forge und NeoForge | T-33 |
| OpenComputers | `thirdparty/opencomputers/` (1.12.2) | fehlt, Anleitung ist noch dabei | Technisch blockiert | Auf Modrinth nur für Forge bis 1.12.2 | T-34, T-32 |
| Railcraft, IGW-Mod | `thirdparty/Railcraft.java`, `IGWMod.java` (1.12.2) | fehlt | Technisch blockiert | Forge-Mods für 1.12.2, für Fabric nicht relevant | T-36 |
| Leitungen, Behälter, Strom anderer Mods | Forge-Schnittstellen | `mod/platform/transfer/` | Teilweise portiert | Gegenstände von oben einsetzen: `FeatureTests.plateRollerWorks`. Flüssigkeiten ab 1.17.1: `PipeTests` mit einem Behälter, der nur die Fabric Transfer API kennt. Mit echten anderen Mods ungeprüft, in 1.12.2 und 1.14.4 eingeschränkt | T-28, T-35 |
| Rechte-Mods | Forge-Schnittstelle | Fabric Permissions API | Build erfolgreich | – | T-35, T-44 |

## Ressourcen

| Funktion | Forge | Fabric | Status | Nachweis | Aufgabe |
|---|---|---|---|---|---|
| Fahrzeugdefinitionen: 20 Loks, 14 Güterwagen, 3 Personenwagen, 11 Tender, 3 Kesselwagen, 1 Handwagen | `assets/rolling_stock` | gleich, Gewichte einiger Loks und Werte für Dampf geändert | Im Spiel getestet | `StockTests.allStockCanBePlaced` | T-10 |
| Modelle, Texturen, Klänge | `assets/models`, `assets/sounds` | gleich, dazu Schreibmaschine, Schriften, Bremsklänge | Bereits vorhanden | `diff -rq`: keine Datei aus `master` fehlt | – |
| Sprachen | `assets/lang` (7) | gleich | Teilweise portiert | Deutsch vollständig: Unit-Test `LanguageTest`. In fünf Sprachen fehlen noch Texte | T-29 |
| Ressourcenpakete mit eigenen Fahrzeugen | `registry/DefinitionManager.java` | gleich | Bereits vorhanden | Codevergleich, kein fremdes Paket ausprobiert | – |
| Handbuch | `assets/wiki` | gleich | Bereits vorhanden | Gleiche Dateien | T-32 |
