# Arbeitsprotokoll

Neueste Einträge oben. Offene Aufgaben stehen in [`TASKS.md`](TASKS.md), der Stand der Funktionen in [`FEATURE_PARITY_MATRIX.md`](FEATURE_PARITY_MATRIX.md).

## 01.01.2027

### Arbeitsstränge
| Zweig | Aufgabe | Bereich | Stand |
|---|---|---|---|
| `fabric/multiversion` | Bodensystem, Türen, Wagenwechsel, Zusammenführen, Dokumente | `entity/EntityRidableRollingStock`, `registry/EntityRollingStockDefinition`, `util/floor`, `WalkScenario`, `StockTests` | Bodensystem umgebaut |
| `fabric/feature-parity` | Vergleich mit Forge, Prüfung auf neue Forge-Änderungen | `FEATURE_PARITY_MATRIX.md`, `TASKS.md`, `UPSTREAM_SYNC.md`, `fabric/tools/upstream.py`, `fabric-upstream-check.yml` | zusammengeführt (de331c1f) |
| `fabric/transparent-parts` | Glas und Fenster (T-02) | `mod/render`, `model/ModelState` | läuft |
| `fabric/forge-fixes` | T-03 bis T-07, T-09, T-11, T-29, T-39 | Netzwerkpakete, Lua, Dampflok, Anzeigen, Sprachdateien | läuft |

### Ergebnisse
- **Bodensystem:** Die aus der Modellgeometrie berechneten Wände versperrten Türen und Durchgänge. Sie sind entfernt, es gilt wieder die Logik der Forge-Version (527be15b).
- **Messfehler gefunden:** Der Testzug stand in 1.21.1 knapp hinter dem Gleisende und fuhr deshalb nicht zurück. Mit 1100 m Gleis besteht der Test (92788acd).
- **Mehrspieler:** Eigenständiger Server mit zwei Spielern besteht in 1.21.1 und 26.3.
- **Anzeigen:** `clamp` und `invert` rechnen wie in der JSON beschrieben (6a445160).
- **Zurücksetzen im Zug:** Ursache behoben, siehe Abschnitt `IMMERSIVE_RAILROADING_STABILITY` in [`PORTING_STATUS.md`](PORTING_STATUS.md) (61210bab, 78fa2c08).
- **Releases:** Sie bleiben Entwürfe, bis sie jemand von Hand veröffentlicht (a391a308).

### Offene Beobachtungen
- In 1.21.1 reagierte der Motor in einem Lauf nicht auf den Tastendruck. Das ließ sich nicht wiederholen.
