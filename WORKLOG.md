# Arbeitsprotokoll

Neueste Einträge oben. Offene Aufgaben stehen in [`TASKS.md`](TASKS.md), der Stand der Funktionen in [`FEATURE_PARITY_MATRIX.md`](FEATURE_PARITY_MATRIX.md).

## 02.01.2027
- **Fernsteuerung:** `InputScenario` prüft, dass eine ferngesteuerte Lok in 600 Blöcken Entfernung geladen bleibt, in allen 13 Versionen.
- **1.14.4, geladene Fahrzeuge:** Minecraft 1.14.4 verlängert ein vorhandenes Chunk-Ticket nicht. Die Chunks von Fahrzeugen, die geladen bleiben sollen, liefen deshalb jede Sekunde ab, eine weit entfernte ferngesteuerte Lok wurde entladen. `ChunkManager` ersetzt das Ticket dort jetzt. Aufgefallen ist es erst, als `InputScenario` 700 Blöcke vom Ursprung entfernt stattfand: Vorher lag die Lok je nach Welt im Startbereich, der immer geladen ist.
- **Hänger in Minecraft 1.21.1:** Wer die Welt verlässt, während nach einem weiten Teleport noch Chunks laden, kann beim Speichern in einer Endlosschleife landen (`ChunkMap.scheduleUnload` reiht sich selbst immer wieder ein). In einer Welt ohne Gleise und Fahrzeuge nachgestellt, nicht von der Mod verursacht und deshalb nicht geändert. Die Tests warten vorher kurz und beenden ein hängendes Spiel nach zwei Minuten selbst.
- **Weitere Menüs:** `ToolMenuScenario` bedient Gleistauscher, Gleiserweiterungen und Textfelder. Drei Fehler behoben: Die Prüfung auf dem Server lehnte einen neuen Gleistauscher ab, weil er den Namen statt der Kennung des Gleises enthielt. Das Menü der Textfelder suchte den Wagen über den Mauszeiger und stürzte ab, wenn dort nichts war, es bekommt ihn jetzt beim Öffnen. Außerdem zeigte es den falschen Zeilenabstand.
- **Loks:** `EngineTests` prüft Sand, Totmannschalter und dynamische Bremse. Kein Fehler im Port gefunden. Sand wird wie in der Forge-Version nie verbraucht, das bleibt nach Entscheidung vom 02.01.2027 vorerst so (T-45).
- **Menüs:** `MenuTests` verschiebt Gegenstände, `MenuScenario` bedient das Gleismenü mit Maus und Tastatur, beides in allen 13 Versionen. Dabei kamen sechs Fehler heraus, alle behoben (siehe bekannte Fehler in `PORTING_STATUS.md`).
- **Tests:** Der Hebeltest und `scriptsRunEachTick` hängen nicht mehr von der Rechnerlast ab. Der Bedienungstest in 1.12.2 konnte beim Verlassen der Welt hängen bleiben (Verbindung innerhalb der gesperrten Aufgabenliste getrennt), er tut das jetzt im Tick. Die Mod selbst war davon nicht betroffen.
- **CC:Tweaked:** `AugmentTests.computersRunPrograms` lässt echte Computer Lua-Programme ausführen. Behoben: Die Meldung, dass kein Zug mehr auf dem Gleis steht, ging verloren, sobald sich dabei das Redstone-Signal änderte. Stellbefehle laufen jetzt im Takt des Servers statt im Thread des Computers.
- **Texte auf eigenständigen Servern:** Der Server kannte die Texte der Mod nicht und nannte zum Beispiel nur den Schlüssel des Detektors. Jetzt liest er die englischen Texte selbst (`mod/text/EnglishTexts.java`), wie Forge es tut.
- **Leitungen:** `PipeTests` prüft ab 1.17.1 Flüssigkeiten zwischen Kesselwagen und fremden Behältern über die Fabric Transfer API, mit Be- und Entladen und zurückgenommenen Vorgängen.
- **Funkfernsteuerung:** Der Client merkte sich die Lok beim Verlassen einer Welt. Nach erneutem Beitritt blieb die Fernsteuerung deshalb ohne Wirkung. Behoben.
- **Tasten in 1.12.2:** Liegen mehrere Funktionen auf derselben Taste, wirkte nur eine davon, etwa beim Lösen der Zugbremse. Jetzt wird die Tastatur wie in den neueren Versionen direkt abgefragt.
- **Eingaben:** `InputScenario` prüft Tasten, Hebel und Funkfernsteuerung, besteht in allen 13 Versionen und gehört zum Ablauf von `Test Fabric`.
- **Workflows:** Sie verglichen nur mit dem letzten Push. Ein abgebrochener Lauf wurde so nie nachgeholt, und der nächste war grün, ohne etwas zu testen. Jetzt zählt der letzte erfolgreiche Lauf (b395af61). Verweigerte Downloads von Bibliotheken werden wiederholt.

## 01.01.2027

### Arbeitsstränge
| Zweig | Aufgabe | Bereich | Stand |
|---|---|---|---|
| `fabric/multiversion` | Bodensystem, Türen, Wagenwechsel, Zusammenführen, Dokumente | `entity/EntityRidableRollingStock`, `registry/EntityRollingStockDefinition`, `util/floor`, `WalkScenario`, `StockTests` | Bodensystem umgebaut |
| `fabric/feature-parity` | Vergleich mit Forge, Prüfung auf neue Forge-Änderungen | `FEATURE_PARITY_MATRIX.md`, `TASKS.md`, `UPSTREAM_SYNC.md`, `fabric/tools/upstream.py`, `fabric-upstream-check.yml` | zusammengeführt (de331c1f) |
| `fabric/transparent-parts` | Glas und Fenster (T-02) | `mod/render`, `model/ModelState` | zusammengeführt |
| `fabric/forge-fixes` | T-03 bis T-07, T-09, T-11, T-29, T-39 | Netzwerkpakete, Lua, Dampflok, Anzeigen, Sprachdateien | zusammengeführt, dazu T-14 bis T-20, T-24, T-25, T-40, T-41 |

### Ergebnisse
- **Glas:** Gruppen mit `ALPHA` im Namen wurden seit cc332dcb ohne Mischung gezeichnet, auch in `master`. Jetzt scheinen 43 bis 62 % des Hintergrunds durch, vorher nichts (083fe1a9).
- **Workflows:** Liegen auch auf `master` und bauen von dort `fabric/multiversion`.
- **Bodensystem:** `WalkScenario` besteht in allen 13 Versionen.
- **Bodensystem:** Die aus der Modellgeometrie berechneten Wände versperrten Türen und Durchgänge. Sie sind entfernt, es gilt wieder die Logik der Forge-Version (527be15b).
- **Messfehler gefunden:** Der Testzug stand in 1.21.1 knapp hinter dem Gleisende und fuhr deshalb nicht zurück. Mit 1100 m Gleis besteht der Test (92788acd).
- **Mehrspieler:** Eigenständiger Server mit zwei Spielern besteht in allen 13 Versionen, auch nach einem Neustart. Dabei kamen die Abstürze in 1.12.2, 1.14.4 und 1.16.5 heraus (siehe bekannte Fehler in `PORTING_STATUS.md`).
- **Shader:** Fenster, Fahrzeuge und Gleise bestehen mit Iris in den elf Versionen ab 1.16.5. In 1.16.5 waren sie vorher unsichtbar.
- **Spieltests:** Sieben neue Klassen bestehen in allen 13 Versionen (`fabric/forge-fixes`).
- **Anzeigen:** `clamp` und `invert` rechnen wie in der JSON beschrieben (6a445160).
- **Zurücksetzen im Zug:** Ursache behoben, siehe Abschnitt `IMMERSIVE_RAILROADING_STABILITY` in [`PORTING_STATUS.md`](PORTING_STATUS.md) (61210bab, 78fa2c08).
- **Releases:** Sie bleiben Entwürfe, bis sie jemand von Hand veröffentlicht (a391a308).

### Offene Beobachtungen
- In 1.21.1 reagierte der Motor in einem Lauf nicht auf den Tastendruck. Das ließ sich nicht wiederholen.
