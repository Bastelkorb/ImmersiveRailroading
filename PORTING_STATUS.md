# Portierungsstand: Immersive Railroading für Fabric

Stand: 01.01.2027, Branch `fabric/multiversion`, Quellcode unter [`/fabric/`](fabric/). Das Forge-Projekt im Hauptordner ist unverändert.

## Minecraft-Versionen

Geplant sind 13 ausgewählte Versionen, jede mit eigener JAR. Zwischenversionen bekommen nur dann ein eigenes Ziel, wenn es technisch nötig ist oder gewünscht wird. Die JARs laufen außerdem in 1.20 (mit der JAR für 1.20.1), 1.21 (1.21.1), 26.1.1 und 26.1.2 (26.1) sowie 26.4 (26.4.1). Dort hat die fertige JAR denselben Client-Durchlauf bestanden.

<!-- targets: written by fabric/tools/versions.py docs -->
| Minecraft | Loader | Java | Stand | Build | Tests | Bekannte Probleme |
|---|---|---:|---|---|---|---|
| 1.12.2 | Legacy Fabric | 8 | unterstützt | baut | Spieltests bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden | Strom und Flüssigkeiten lassen sich nur zwischen Blöcken dieser Mod austauschen, da es für Legacy Fabric keine gemeinsame Schnittstelle mit anderen Mods gibt. Eimer funktionieren.; Flüssigkeiten sind nur Wasser und Lava, da andere Mods für 1.12.2 keine anmelden können. |
| 1.14.4 | Fabric | 8 | unterstützt | baut | Spieltests bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden, Client bestanden | Tanks anderer Mods werden nicht erkannt, da Fabric vor 1.16 keine gemeinsame Schnittstelle für Flüssigkeiten hat. Eimer und die Tanks dieser Mod funktionieren.; Rechte lassen sich nicht über Rechte-Mods vergeben, es zählt der Operator-Status.; Unter Windows endet das Spiel nach dem Schließen mit dem Fehlercode 0xC0000409. Das passiert auch ohne diese Mod, die Welt ist dann schon gespeichert. |
| 1.16.5 | Fabric | 8 | unterstützt | baut | Spieltests bestanden, Client bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden |  |
| 1.17.1 | Fabric | 16 | unterstützt | baut | Spieltests bestanden, Client bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden |  |
| 1.18.2 | Fabric | 17 | unterstützt | baut | Spieltests bestanden, Client bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden |  |
| 1.19.4 | Fabric | 17 | unterstützt | baut | Spieltests bestanden, Client bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden |  |
| 1.20.1 | Fabric | 17 | unterstützt | baut | Spieltests bestanden, Client bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden |  |
| 1.21.1 | Fabric | 21 | unterstützt | baut | Spieltests bestanden, Client bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden |  |
| 1.21.4 | Fabric | 21 | unterstützt | baut | Spieltests bestanden, Client bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden |  |
| 1.21.11 | Fabric | 21 | unterstützt | baut | Spieltests bestanden, Client bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden |  |
| 26.1 | Fabric | 25 | unterstützt | baut | Spieltests bestanden, Client bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden | Mit Sodium 0.8.7 und Shadern stürzt das Spiel ab (Fehler in Sodium), ab Sodium 0.8.9 nicht mehr |
| 26.3 | Fabric | 25 | unterstützt | baut | Spieltests bestanden, Client bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden | Startprogramme ohne die Java-Option -XX:StackShadowPages=32 des offiziellen Launchers: Minecraft 26.3 stürzt auf manchen Grafikkarten beim Laden ab, auch ohne diese Mod |
| 26.4.1 | Fabric | 25 | unterstützt | baut | Spieltests bestanden, Client bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden | Startprogramme ohne die Java-Option -XX:StackShadowPages=32 des offiziellen Launchers: wie bei 26.3 kann Minecraft auf manchen Grafikkarten beim Laden abstürzen, auch ohne diese Mod |
<!-- /targets -->

Alles ab hier beschreibt den Stand für 1.21.1, die Version, in der der Port entstanden ist.

## Statusstufen

Noch nicht untersucht → Analysiert → In Entwicklung → Teilweise implementiert → Implementiert → Build erfolgreich → Im Spiel getestet → [x] Vollständig abgeschlossen

„Im Spiel getestet“ heißt: Das Verhalten wurde in einem laufenden Minecraft geprüft, entweder
- **S**: automatischer Spieltest auf einem echten Minecraft-Server ohne Client (`gradlew runGametest`) oder
- **C**: automatischer Durchlauf in einem echten Client mit Einzelspielerwelt (`gradlew runClientTest`), dessen Bildschirmfotos angesehen wurden, oder
- **M**: Netzwerkspiel mit zwei echten Clients auf einem Rechner (`gradlew runHostTest` und `runGuestTest`), oder
- **D**: eigenständiger Server mit der fertigen JAR und zwei echten Clients (`gradlew runFinishedServer`, `runGuestTest` und `runWatcherTest`).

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
| `master` | Hat eine neuere Lua-Schnittstelle (`lua/`), die in `lua-steam` fehlt. Ihre in `lua-api/` beschriebenen Namen (`Event`, `vec`, `wait`, Einheiten bei `IR.getSpeed` usw.) funktionieren jetzt zusätzlich zu denen aus `lua-steam` |
| `feat/braking-sim` | In der Basis enthalten. Die übrigen Unterschiede sind ältere Fassungen derselben Stellen |
| `feat/steam-physics` | In der Basis enthalten |
| `feat/turntable-track` | In der Basis enthalten |
| `feat/steam-engine-gui` | Nicht übernommen. Der Zweig besteht aus einem Versuch („test: gui with background image“) mit fest eingetragenen Positionen für ein Hintergrundbild; das bisherige Menü bleibt |

## IMMERSIVE_RAILROADING_STABILITY

Stand: 01.01.2027. Dieser Abschnitt hält fest, welche Abnahmekriterien der Stabilisierung belegt sind. Messwerte stammen aus automatischen Läufen im echten Spiel, von Hand hat noch niemand gespielt.

| Kriterium | Stand | Nachweis |
|---|---|---|
| Kein Zurücksetzen beim Stehen und Laufen im fahrenden Zug | Im Spiel getestet | `WalkScenario`, Bild für Bild gemessen. In allen 13 Versionen, auch nach dem Umbau des Bodensystems |
| Kein Sprung bei Aussetzern des Servers (1,5 s) | Im Spiel getestet | `WalkScenario`, „lag of the server“ |
| Steigung und Kurve | Im Spiel getestet | `WalkScenario`, „hill and curve“ |
| Offene Türen sind frei, geschlossene halten auf | Im Spiel getestet | `StockTests.openDoorsAreFree` für alle Fahrzeuge, `WalkScenario`, „closed doors“ |
| Wechsel zwischen gekuppelten Wagen, im Stand und in der Fahrt, hin und zurück | Im Spiel getestet | `WalkScenario`, „next car“ und „through the moving train“, in allen 13 Versionen |
| Eigenständiger Server mit zwei Spielern | Im Spiel getestet | `runFinishedServer`, `runGuestTest`, `runWatcherTest` in allen 13 Versionen am 01.01.2027, dazu ein Neustart mit derselben Welt |
| FLOOR, CEIL, `clamp`, `invert`, `toggle` | Build erfolgreich | Rechentests, Anzeige im Spiel über `runClientTest` |
| Bremsweg, lange Züge, Handbremse am Hang | Im Spiel getestet | `PhysicsTests` in allen 13 Versionen |
| Glas und Fenster wie in Forge | Im Spiel getestet | `runGlassTest` in allen 13 Versionen, mit Iris und einem eigenen Shaderpaket `runShaderTest` in den elf Versionen ab 1.16.5 |
| Fehler aus dem Vergleich mit Forge | In Entwicklung | Zweig `fabric/forge-fixes`, siehe [`TASKS.md`](TASKS.md) |

**Ursache des Zurücksetzens:** Der Server bewegte den Mitfahrer nach den Tasten und schickte das Ergebnis dem Spieler, der inzwischen weiter war. Jetzt bewegt sich der Spieler sofort selbst, der Server rechnet dieselben Schritte mit demselben Code nach und antwortet nur bei einer Abweichung (`RiderMovement`).

**Boden:** wie in Forge. Begehbar ist die `FLOOR`-Fläche des Modells oder das Rechteck aus der Fahrzeugdefinition. Im Weg sind nur der Rand des Bodens und geschlossene Türen, sichtbare Wände und Sitze dagegen nicht. Wer das Ende des Bodens erreicht, kommt bei offenen Durchgangstüren in den gekuppelten Wagen.

**Zu wissen:** `clamp` und `invert` in Anzeigen rechnen jetzt so, wie sie in der JSON stehen. Pakete, die ihre Schwellen auf das alte Verhalten abgestimmt haben, sehen anders aus. Mitgelieferte Fahrzeuge benutzen beides nicht. Fährt ein Drehgestell über das Gleisende hinaus, bleibt der Zug stehen, wie in Forge.

Immersive Engineering beginnt erst, wenn alle Zeilen belegt sind.

## Übersicht

| System | Status | Geprüft |
|---|---|---|
| Gradle-Projekt, Start von Client und Server | Im Spiel getestet | S, C |
| Gleise (alle Typen) | Im Spiel getestet | S, C |
| Weichen, Drehscheibe, Schiebebühne | Im Spiel getestet | S |
| Fahrzeuge: aufstellen, speichern, darstellen | Im Spiel getestet | S, C |
| Fahrphysik, Kuppeln | Im Spiel getestet (Grundfunktionen) | S, C |
| Dampflokomotiven | Im Spiel getestet (Kessel, Fahren, Tender) | S |
| Diesellokomotiven | Im Spiel getestet (Grundfunktionen) | S, C |
| Elektrische Antriebe | Build erfolgreich | – |
| Führerstand und Bedienung | Teilweise im Spiel getestet | C |
| Modelle, Rendering, Rauch | Im Spiel getestet, auch mit Shadern | C |
| Menüs und Inventare | Im Spiel getestet | S, C |
| Maschinen (Multiblöcke) | Im Spiel getestet (Bau und Fertigung aller fünf) | S, C |
| Netzwerk und Mehrspieler | Im Spiel getestet (zwei Clients) | C, M |
| Eigenständiger Server mit Mitspielern | Im Spiel getestet (fertige JAR, zwei Clients, Neustart) | S, D |
| Verteilbare JAR | Im Spiel getestet | C |
| Lua | Im Spiel getestet (Grundfunktionen, beschriebene Namen, Lua-Gleis) | S |
| Ton | Im Spiel getestet (Abspielen, nicht Klang) | C |
| Konfiguration und Rechte | Build erfolgreich, Menü öffnet sich | C |
| CC:Tweaked | Im Spiel getestet | S |
| Iris | Im Spiel getestet mit dem Shaderpaket aus `src/gametest/shaderpack`, verbreitete Shaderpakete nicht | C |
| LambDynamicLights | Im Spiel getestet | C |

## Systeme im Einzelnen

Pfade beziehen sich auf `src/main/java/cam72cam/immersiverailroading/` im Original und denselben Pfad unter `fabric/`. `mod/` steht für `fabric/src/main/java/cam72cam/mod/`.

### Plattformschicht (Universal Mod Core)
- **Status:** Im Spiel getestet
- **Original:** eigenständige Bibliothek, die Minecraft und Forge/NeoForge kapselt.
- **Fabric:** im Port enthalten, `mod/`. Start über `mod/platform/UMCFabric`, `UMCFabricClient`, `UMCFabricServer`. Fehlende Forge-Ereignisse kommen aus der Fabric API oder aus `mod/mixin/fabric`.
- **Unterschiede:** Gegenstände, Flüssigkeiten und Energie werden anderen Mods über die Fabric Transfer API und Team Reborn Energy angeboten (`mod/platform/transfer`). Startdaten von Entitäten werden in Paketreihenfolge gelesen (`MixinClientPacketListener`). Erzeugte Daten zählen als bekanntes Datenpaket, damit Welten nicht als „experimentell“ gelten.
- **Fehlt:** Flüssigkeiten sind ab 1.17.1 gegen die Schnittstelle getestet (`PipeTests`), der Austausch mit echten anderen Mods nicht.
- **Tests:** S, C

### Gleissystem
- **Status:** Im Spiel getestet
- **Original:** `track/`, `tile/TileRail*.java`, `blocks/`, `items/ItemTrackBlueprint.java`, `util/RailInfo.java`, `util/TrackSnapUtil.java`
- **Fabric:** unveränderte Berechnung, neue Block- und Item-Anbindung.
- **Unterschiede:** Bahnübergänge ohne angrenzendes Gleis ersetzten im Original den Bodenblock. Sie liegen jetzt auf dem Boden (`TrackSnapUtil`).
- **Tests:** S: alle Gleistypen legen, abbauen, speichern und laden. C: Darstellung aller Typen, Gleismenü, Vorschau des Bauplans.
- **Gleiserweiterungen:** S: Detektor gibt Redstone aus, Loksteuerung stellt den Fahrregler, Gegenstände werden aus einer Kiste geladen und wieder entladen, Wasser wird entladen.
- **Hinweis:** Die Standardschwellen sind dunkel, weil Textur und Material des Originals so angelegt sind.
- **Texturprüfung (C, 31.12.2026):** alle 52 Fahrzeuge mit allen Lackierungen, die drei Gleisstile mit fünf Gleisbetten, Gegenstände, Maschinen und Menüs fotografiert und angesehen, keine fehlenden Texturen. Behoben wurden:
  - Gleisbett aus Grasblöcken ohne Oberseite. Der Fehler steckt auch im verwendeten Schneidealgorithmus der NeoForge-Vorlage.
  - Bruchpartikel der eigenen Blöcke in Grasfarbe statt metallisch.
  - Bruchpartikel eigener Gegenstände mit der Fehlertextur von Minecraft.
  - Gleisbett in der Vorschau des Bauplans und im Gleismenü lag ab 1.14.4 komplett auf einem einzigen Block, Gleiserweiterungen saßen im Inventar zu tief (01.01.2027, auch in der Vorlage für Forge ab 1.20.1 enthalten).
- **Unverändert aus dem Original:** `handcart_1` verweist auf eine fehlende `Texture.png`, das Modell wird von keinem Fahrzeug benutzt. Fensterscheiben haben einzelne deckende Bildpunkte.
- **Weitere Erweiterungen:** S: Das Kuppelgleis löst und schließt Kupplungen, das Türgleis öffnet und schließt Außentüren per Redstone, die Gleisbremse bremst nur mit Signal, das Lua-Gleis startet sein gespeichertes Skript und steuert Lok und Redstone.
- **Ohne Funktion wie im Original:** Der Wassertrog (`WATER_TROUGH`) ist dort auskommentiert.
- **Offen:** Flüssigkeiten in einen Wagen laden.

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
- **Fahren:** S: Eine K4 fährt mit Dampf über 20 m; rückwärts kuppelt sie den Tender an und übernimmt dessen Wasser. Der Kesseldruck wird im Test vorgegeben, das Aufheizen prüft ein eigener Test.
- **Offen:** Kohle aus dem Tender, Kesselexplosion, Zylinderhähne, eine vollständige Fahrt vom kalten Kessel an.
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
- **Tests:** C: Anzeigen im Führerstand. Mit `runFinishedJar -Pscenario=input` (1.12.2: `runInputTest`) in allen 13 Versionen: Tasten für Motor, Fahrregler, Richtungswender, Bremsen, Hupe, Glocke und Menü; Hebel mit Maus und Mausrad; Funkfernsteuerung auf 40 m, auch nach erneutem Beitritt.
- **Grenze des Tests:** Nur die Abfrage der Tastatur selbst wird ersetzt, alles danach läuft wie im Spiel.
- Sand, Totmannschalter und dynamische Bremse wirken auf dem Server (`EngineTests`). Sand wird wie in der Forge-Version nie verbraucht, das bleibt vorerst so (T-45).

### Rendering
- **Status:** Im Spiel getestet
- **Original:** `model/`, `render/`; OBJ-Modelle über `mod/model/obj`
- **Tests:** C: Fahrzeuge innen und außen, Gleise, Maschinen, Rauch, Gegenstände in Hand und Menü.
- **Offen:** verbreitete Shaderpakete, Lichter bei Nacht, Leistung mit vielen Fahrzeugen.

### Menüs und Inventare
- **Status:** Im Spiel getestet
- **Original:** `gui/`
- **Fabric:** `mod/gui`, Behälter über `ExtendedScreenHandlerFactory`.
- **Unterschiede:** Das Pinsel-Menü schließt sich, wenn kein Fahrzeug anvisiert ist. Im Original führte das zu einem Nullzugriff.
- **Tests:** C: Gleise, Gleistauscher, Pinsel, Einstellungen, Gießerei, Plattenwalze, Dampfhammer, Inventare von Diesellok, Güterwagen, Dampflok und Tender, fünf Kreativ-Tabs. Gleismenü mit Textfeld, Eingabetaste, Knöpfen (Links- und Rechtsklick) und Schieberegler bis zum Gegenstand auf dem Server (`MenuScenario`, Teil von `-Pscenario=input`). S: Gegenstände zwischen Spieler, Güterwagen und Lok verschieben, nur passende Gegenstände in der Lok, Schließen ohne Wagen (`MenuTests`). Beides in allen 13 Versionen.
- Gleistauscher, Filter und Einstellungen der Gleiserweiterungen und das Menü der Textfelder werden mit Maus und Tastatur bedient, bis zum Ergebnis auf dem Server (`ToolMenuScenario`, in allen 13 Versionen).

### Maschinen
- **Status:** Im Spiel getestet
- **Original:** `multiblock/`, `tile/TileMultiblock.java`
- **Tests:** S: alle fünf Maschinen lassen sich bauen, die Plattenwalze fertigt Platten, die Schienenwalze Schienen, die Kesselwalze Kesselteile, der Dampfhammer bearbeitet Rohteile, die Gießerei schmilzt Stahl und gießt eine Schiene. C: Darstellung und Menüs.
- **Offen:** Fertigung vollständiger Fahrzeuge aus allen Einzelteilen.

### Netzwerk und Mehrspieler
- **Status:** Im Spiel getestet mit zwei Clients
- **Original:** `net/`; **Fabric:** `mod/net`, `mod/platform/SpawnDataPayload`
- **Tests:** C: Positionen, Fahrzeugdaten, Tastenpakete zwischen integriertem Server und Client. M: Ein Gast tritt bei, steigt ein, startet den Motor und fährt; Gastgeber und Server sehen dieselbe Position (Abweichung unter 0,5 m) und den Fahrgast; neu gebautes Gleis erscheint beim Gast; nach dem Verlassen bleibt die Lok stehen und ist leer.
- **Eigenständiger Server:** D: Zwei Spieler treten bei, einer fährt die Lok, der andere sieht Fahrt und Fahrer; danach startet der Server neu und die Lok steht an genau derselben Stelle. Alles auf einem Rechner und ohne Kontoprüfung.
- **Offen:** viele Spieler, schlechte Verbindung, Server unter Linux.

### Lua
- **Status:** Im Spiel getestet (Grundfunktionen)
- **Original:** `script/`, Beispiele und Beschreibung in `lua-api/`
- **Fabric:** LuaJ 3.0.1 (JSE) statt der vom Original gebündelten Variante; fehlende Textfunktionen in `script/JseStringLib.java`. Das Paket `lua/` aus `master` ist nicht als Code übernommen, seine Schnittstelle aber in `script/` nachgebildet.
- **Abweichung zu `master`:** `IR.getBoilerPressure()` ohne Einheit liefert wie in `lua-steam` den Anteil am Höchstdruck (0 bis 1). Mit Einheit liefert es den Druck.
- **Behobene Fehler des Originals:** `IR.getBoilerTemp` lieferte immer 0; Funktionen mit mehreren Varianten (`IR.getStat`) funktionierten nur in einer davon; weggelassene Argumente führten zu Fehlern; Positionen unter null wurden falsch gerundet.
- **Tests:** S: ein Skript steuert ein Fahrzeug.
- **Offen:** Textfelder, eigene Klänge, Ereignisse, Weltzugriff.

### Ton
- **Status:** Teilweise im Spiel getestet
- **Original:** `sound/`, `ConfigSound.java`; **Fabric:** `mod/sound`
- **Tests:** C: Motor, Hupe und Räder werden abgespielt.
- **Offen:** Klang, Lautstärke und Entfernung wurden nicht angehört.

### Optionale Integrationen
- **Status:** siehe unten. Keine davon ist zum Spielen nötig. Der gesamte Client-Durchlauf besteht auch mit allen vier Mods zusammen (`-Pintegrations`).
- **CC:Tweaked 1.116.2:** Im Spiel getestet. Detektor- und Loksteuerungs-Gleis als Peripheriegerät (`thirdparty/ComputerCraft.java`); S: Lokdaten lesen, Fahrregler stellen. Programme auf echten Computern empfangen Ereignisse und steuern Loks (`AugmentTests.computersRunPrograms`).
- **Iris:** mit einem eigenen Shaderpaket in 1.16.5 bis 26.4.1 geprüft (`gradlew runShaderTest -Pintegrations -Pscenario=glass`). Für 1.12.2 und 1.14.4 gibt es kein Iris. Relief- und Glanzkarten (`mod/mixin/feat/iris_pbr`) sind ungeprüft, das Testpaket benutzt sie nicht.
- **LambDynamicLights 4.8.7:** Im Spiel getestet. C: Der Scheinwerfer einer Diesellok beleuchtet nachts den Boden und erlischt mit dem Schalter im Führerstand (`mod/render/Light.java`). Ohne diese Mod leuchten nur die Lampen selbst. Entfernte Lichter blieben im Original im Speicher; das ist behoben.
- **Rechte-Mods:** über die Fabric Permissions API
- **Nicht enthalten:** Immersive Engineering und OpenComputers; die Anbindung des Originals wurde nicht übernommen.

## Zuletzt gefundene Fehler

| Versionen | Fehler | Stand |
|---|---|---|
| 1.21.11 bis 26.4.1 | `.gitignore` schloss unter Windows die Shader aus, auf GitHub gebaute JARs hatten keine | behoben, `check_jar.py` und `versions.py verify` melden es |
| 1.12.2, 1.14.4 | Der eigenständige Server stürzte beim Start ab: Klassen des Clients in Lambdas, in 1.12.2 dazu zehn Methoden, deren Namen auf dem Server fehlen | behoben (86f25a10, ecdc54eb) |
| 1.14.4, 1.16.5 | Wer zusah, wie ein anderer Spieler einsteigt, stürzte ab, weil der eigene Spieler unter einer fremden Nummer gespeichert war | behoben |
| 1.14.4 | Der Sitz eines Spielers, der das Spiel verlässt, blieb für immer belegt | behoben |
| 1.16.5 | Mit Iris und Shadern fehlten Fahrzeuge und Gleise, danach lagen sie ganz im Schatten | behoben (5b05dcb0, b1091eaa) |
| 1.17.1 bis 1.21.4 | Schotter in der Vorschau als ganzer Block oder gar nicht gezeichnet | behoben |
| 1.17.1 bis 1.21.4 | Rote Sperrmarkierung der Vorschau schien durch Blöcke | behoben |
| 1.17.1 bis 1.19.4 | Vorschau im Gleistauscher winzig in der Ecke | behoben, in 1.17.1, 1.18.2 und 1.19.4 im Spiel bestätigt |
| 1.21.1, 1.21.4 | Dunkler Hintergrund des Spiels lag über Schrift und Vorschau unserer Menüs | behoben, in beiden im Spiel bestätigt |
| 1.14.4 bis 1.21.4 | Langes Gleis blieb unsichtbar, bis sein Anfang einmal im Blickfeld war | behoben, in 1.14.4, 1.16.5, 1.17.1 und 1.21.4 im Spiel bestätigt |
| 1.12.2 | Gegenstände, die nicht in eine Lok gehören, verschwanden beim Hineinlegen | behoben, `MenuTests` |
| alle | Mit Umschalt gelangte Sand nicht in die Lok, das Menü eines entfernten Wagens blieb auf dem Server benutzbar | behoben, `MenuTests` |
| 1.14.4 bis 26.1 | Die Eingabetaste schloss Menüs nicht | behoben, `MenuScenario` |
| alle | Ein neuer Gleistauscher übernahm Spurweite und Gleisbett nicht, solange kein anderes Gleis gewählt war | behoben, `ToolMenuScenario`, `PacketTests` |
| alle | Das Menü der Textfelder ließ das Spiel abstürzen, wenn man den Wagen beim Öffnen nicht mehr ansah | behoben, `ToolMenuScenario` |
| alle | Das Menü der Textfelder zeigte beim Öffnen den Abstand der Buchstaben auch als Zeilenabstand (so auch in Forge) | behoben, `ToolMenuScenario` |
| 26.3, 26.4.1 | Ein Linksklick auf Knöpfe wirkte wie ein Rechtsklick, der Rechtsklick gar nicht | behoben, `MenuScenario` |
| 1.21.11 bis 26.4.1 | Schieberegler in Menüs änderten nichts | behoben, `MenuScenario` |
| alle, auch das Original | Länge von Kurventeilen bis zu 10 % zu kurz, dadurch Neigung und Versatz geteilter Kurven verschoben | behoben, Unit-Test |

## Tests ausführen

```
cd fabric
gradlew test             # Unit-Tests der Berechnungen, ohne Spiel
gradlew runGametest      # Spieltests auf einem Server
gradlew runClientTest    # Durchlauf im Client, Bilder in run/clienttest/screenshots
gradlew runGalleryTest   # Bilder aller Fahrzeuge, Lackierungen, Gleisstile und Gegenstände in run/gallery/screenshots
gradlew runWalkTest      # Laufen im Zug, Türen, Wagenwechsel, Steigung und Kurve, Messwerte in run/<Version>/walktest
gradlew runHostTest      # gleichzeitig mit runGuestTest: zwei Clients
gradlew runFinishedJar   # Durchlauf mit der fertigen JAR außerhalb der Entwicklungsumgebung
gradlew runFinishedServer # eigenständiger Server, dazu runGuestTest und runWatcherTest
```

Letztes Ergebnis am 31.12.2026: alle 45 Spieltests und alle Durchläufe ohne Fehler. Mit den optionalen Mods liefen die ersten 33 Spieltests und der vollständige Client-Durchlauf, nicht aber das Netzwerkspiel und die fertige JAR.

## Meldungen im Log ohne Folgen

- `No data fixer registered`
- fehlende Blockmodelle für `block_rail` und `block_rail_gag` (Gleise werden eigens gezeichnet)
- fehlende Marker (Tags) aus Mods, die nicht installiert sind
- `Iris`-Klassen nicht gefunden, wenn Iris fehlt

## Nächste Schritte

1. Die Aufgaben T-14 bis T-28 und T-40, T-41 abschließen, siehe [`TASKS.md`](TASKS.md)
2. Anbindungen an andere Mods testen (T-28)
3. Verbreitete Shaderpakete und Relief- und Glanzkarten prüfen (T-22)
