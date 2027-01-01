# Abgleich mit der Forge-Version

Der Fabric-Port soll dauerhaft möglichst dasselbe können wie die aktuelle Forge-Version. Diese Datei hält fest, bis wohin geprüft wurde und wie neue Änderungen in den Port kommen. Sie ist nie „fertig“.

- Forge-Repository: <https://github.com/Jeronimo97/ImmersiveRailroading>, in Git als `upstream` eingerichtet, nur zum Lesen
- Basis des Ports: Zweig `lua-steam`, Commit `0c438176`
- Vergleich der Funktionen: [`FEATURE_PARITY_MATRIX.md`](FEATURE_PARITY_MATRIX.md), Aufgaben: [`TASKS.md`](TASKS.md)
- Geprüfter Stand für die Automatik: [`fabric/upstream-sync.json`](fabric/upstream-sync.json)

## Zuletzt geprüfter Stand (01.01.2027)

| Zweig | Commit | Datum | Commits ohne Merges, die der Basis fehlen | Ergebnis |
|---|---|---|---:|---|
| `master` | `0cf88cce` | 31.12.2026 | 0 | Vollständig in der Basis. Einzelne Korrekturen gingen beim Zusammenführen verloren, siehe unten |
| `lua-steam` | `0c438176` | 31.12.2026 | 0 | Basis des Ports |
| `feat/braking-sim` | `8b88aa7a` | 31.12.2026 | 169 | Überwiegend neu aufgesetzte Commits der Basis |
| `feat/steam-physics` | `08fbc07c` | 31.12.2026 | 50 | Überwiegend neu aufgesetzte Commits der Basis |
| `feat/turntable-track` | `c739425c` | 31.12.2026 | 7 | In der Basis enthalten |
| `testbuild` | `e7314cd2` | 31.12.2026 | 1 | Nur eine Zeile in `AUTHORS` |
| `test/physic-features` | `4167643a` | 10.04.2026 | 119 | Ältere Fassungen derselben Funktionen |
| `test/my-features-on-master-stuff-performance` | `9d3568d0` | 25.05.2026 | 8 | Ältere Fassungen, in der Basis enthalten |
| `feat/steam-engine-gui` | `5ef548b1` | 12.08.2025 | 1 | Versuch, nicht übernommen |
| `testing` | `8853b84f` | 15.11.2025 | 0 | In der Basis enthalten |
| `original-master` | `ccdc1d5b` | 19.12.2023 | 0 | In der Basis enthalten |

Letztes Tag und letztes Release: `v12` vom 31.12.2026. Die Nummern wurden mehrfach vergeben (`v50` ist älter als `v12`), deshalb vergleicht die Automatik die Liste aller Tags und das Datum der Releases.

Die Entwicklungszweige wurden über die Titel der Commits und die Namen der Funktionen mit dem Port verglichen, nicht Zeile für Zeile.

## Commits seit der Basis

`master` hat seit der Basis keinen neuen Commit. In den Entwicklungszweigen sind diese Commits nicht nur neu aufgesetzt:

| Commit | Zweig | Inhalt | Einordnung | Aufgabe |
|---|---|---|---|---|
| `f35de004`, `36d2d656` | `feat/braking-sim` | Weitere Lua-Funktionen für die Schnittstelle aus `master` | andere technische Umsetzung: Der Port bildet sie in `script/` nach. Der Rechenfehler in `setPerformance` steckt auch hier | T-04 |
| `eece5783` | `feat/braking-sim` | Aufräumen nach dem Zusammenführen | für Fabric nicht relevant | – |
| `b80f8b88`, `7bb808da`, `0bad1cec` | `feat/braking-sim`, `test/physic-features` | Erste Fassung der Bremsen | für Fabric nicht relevant, neuere Fassung ist in der Basis | T-10 |
| `f1a441c1`, `81c48b6d`, `3dfea3f5`, `40194bf1`, `8fb79f18`, `722314a4` | `feat/braking-sim`, `feat/steam-physics`, `test/physic-features` | Erste Fassung der Dampfphysik | für Fabric nicht relevant, neuere Fassung ist in der Basis | T-10 |
| `fd381e44` | `feat/turntable-track`, `test/physic-features` | Getrennte Teile für Grube und Bühne | für Fabric nicht relevant, neuere Fassung ist in der Basis | T-17 |
| `4167643a`, `6cf2de99` | `test/physic-features` | Frühe Fernsteuerung und Korrektur ihrer Tasten | für Fabric nicht relevant, die Basis hat die neuere aus #1687 | T-21 |
| `5ef548b1` | `feat/steam-engine-gui` | Menü der Dampflok mit Hintergrundbild | für Fabric nicht relevant | T-38 |
| `b6a543cb` | `testbuild` | Autorenliste | für Fabric nicht relevant | – |

## Korrekturen aus `master`, die der Basis fehlen

Diese Änderungen stehen im Verlauf der Basis, ihr Inhalt fehlt aber im Code von `lua-steam` und damit im Port. Eine Suche nach neuen Commits kann so etwas nicht finden, nur ein Vergleich der Dateien.

| Inhalt | Einordnung | Aufgabe |
|---|---|---|
| Alte Klänge der Dampflok abschalten, wenn das neue Klangsystem benutzt wird (`3d09420a`, #1690). In `feat/braking-sim` schon richtig | direkt portierbar | T-06 |
| Schnee nur bis zur Höhe des Gleisbetts schmelzen. In `feat/braking-sim` schon richtig | direkt portierbar | T-09 |
| Genaue Prüfung des Detektors | direkt portierbar, aber `lua-steam` weicht mit Absicht ab | T-12 |
| Lua-Schnittstelle im Paket `lua/` (`d1a37dff`, #1696) | andere technische Umsetzung, in `script/` nachgebildet | T-13, T-24 |
| Dämpfung der Klänge im Fahrzeug | andere technische Umsetzung, Entscheidung nötig | T-08 |

## Ablauf

1. **Erkennen:** `.github/workflows/fabric-upstream-check.yml` startet täglich `python fabric/tools/upstream.py check`. Gibt es etwas Neues, steht es in einem Issue mit dem Label `upstream-sync`. Von Hand geht es mit demselben Aufruf; Endcode 0 heißt „nichts Neues“, 3 heißt „neue Änderungen“, alles andere ist ein Fehler.
2. **Ansehen:** Jeden Commit mit dem Port vergleichen. Der Bericht nennt zu jeder Datei das Gegenstück im Port. Merge-Commits zeigt er nicht einzeln, deshalb auch den Vergleich des ganzen Zweigs öffnen.
3. **Einordnen:**
   - direkt portierbar
   - braucht einen Fabric-Adapter
   - andere technische Umsetzung
   - für Fabric nicht relevant
   - blockiert, weil eine Abhängigkeit fehlt
4. **Festhalten:** Aufgabe in `TASKS.md`, Zeile in `FEATURE_PARITY_MATRIX.md`, Commit in den Tabellen oben.
5. **Übernehmen:** In einem eigenen Zweig, mit Test und mit dem Forge-Commit in der Commit-Nachricht. Nie ungeprüft und nie automatisch.
6. **Stand setzen:** `python fabric/tools/upstream.py accept` trägt den aktuellen Stand ein. Kam seit dem Bericht etwas dazu, nur das Geprüfte eintragen: `python fabric/tools/upstream.py accept master=<Commit>`. Die Änderung mit den übrigen Dateien einchecken und danach das Issue schließen.

Etwa alle drei Monate und vor jeder Veröffentlichung zusätzlich den Code selbst vergleichen (`git diff --no-index` zwischen den Ordnern), damit verlorene Korrekturen auffallen.

## Neue Ressourcen

Der Code steht unter der LGPL 2.1 ([`LICENSE`](LICENSE)), die Modelle unter CC BY-NC-SA 4.0 ([`MODEL_LICENSE`](MODEL_LICENSE)). Vor der Übernahme neuer Modelle, Texturen, Klänge oder Schriften ist zu klären:

- Wer hat die Datei gemacht, und steht die Person in `AUTHORS`?
- Nennt der Commit oder die Fahrzeugdefinition eine andere Lizenz oder Quelle?
- Passt die Lizenz zur Weitergabe in der JAR? CC BY-NC-SA verlangt Namensnennung, gleiche Bedingungen und schließt kommerzielle Nutzung aus.

Ist die Herkunft unklar, bleibt die Datei draußen und die Aufgabe ist „blockiert“. Der Bericht führt neue Ressourcen in einem eigenen Abschnitt auf.

## Grenzen

- Die Plattformschicht (Universal Mod Core) und die Anbindungen an andere Mods kommen aus anderen Repositorys und werden noch nicht beobachtet (T-31).
- Der tägliche Ablauf läuft erst, wenn er auf dem Standardzweig `master` liegt, und braucht eingeschaltete Issues (T-30, Schritte in [`CI_CD.md`](CI_CD.md)).
- Die Automatik erkennt Änderungen, sie beurteilt sie nicht.
