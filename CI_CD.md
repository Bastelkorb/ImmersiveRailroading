# Build- und Testabläufe des Fabric-Ports

## Entscheidung: Umbau statt Neuanfang

Die Abläufe des Forge-Projekts (`main.yml`, `branch.yml`, `pioneer.yml`, `release.yml`) laden Universal Mod Core aus fremden Zweigen nach und laden Ergebnisse auf den Server des ursprünglichen Teams. Für Fabric taugt das nicht, deshalb hat der Fabric-Port ein eigenes Gradle-Projekt und eigene Abläufe. Beide Seiten teilen keine Build-Datei, die Forge-Abläufe sind unverändert.

Stonecutter bleibt: Alle Fabric-Versionen ab 1.14.4 entstehen aus einem Quellcode, Unterschiede stehen als Bedingungen an Ort und Stelle. 1.12.2 braucht Legacy Fabric und bekommt ein eigenes Projekt unter `fabric/legacy`, das den gemeinsamen Teil `fabric/common` mitbenutzt.

## Eine Quelle für alle Versionen

`fabric/version-matrix.json` ist die einzige Stelle, an der Versionen eingestellt werden. Gradle, die Abläufe auf GitHub und die Tabellen in der Dokumentation lesen sie.

- `defaults`: was für alle Ziele gilt (Loader, Gradle, Loom). Jedes Ziel kann es überschreiben.
- `targets`: die Build-Ziele mit Java-Versionen (`game` für das Spiel, `compile` zum Übersetzen, `gradle` für Gradle selbst), Fabric API, Namen der Minecraft-Klassen (`mappings`) und Abhängigkeiten.
- `status`: `in-development`, `supported` oder `blocked`. `supported` wird von Hand gesetzt, nie von einer Automatik, und die Prüfung lässt es nur zu, wenn Build, Spieltests, Client und fertige JAR bestanden sind.
- `build` und `tests`: Ergebnis von Build und Tests, getrennt voneinander.
- `compatible_releases`: weitere Minecraft-Versionen, in denen die JAR eines Ziels nachweislich läuft, mit der dort benutzten Fabric API. Die JAR lässt sich genau in ihrer eigenen und diesen Versionen starten.
- `checked_until`: neueste Minecraft-Version, die schon betrachtet wurde.

Bei Spielen mit Java 8 bis 17 übersetzt der Build mit Java 21 und bringt die fertige JAR danach mit JvmDowngrader auf die Java-Version des Spiels.

**Eine weitere Version mit einer vorhandenen JAR prüfen:** im Ordner `fabric` zuerst `gradlew :26.1:collectJar :26.1:gametestJar` (vor 26.1 `remapGametestJar`), dann `gradlew -p compat runFinishedJar -Ptarget=26.1 -Prelease=26.1.2 -Papi=0.155.5+26.1.2`. Besteht der Durchlauf und stimmen die Bilder in `run/compat`, kommt die Version unter `compatible_releases`.

**Ein Ziel hinzufügen:** Eintrag unter `targets` ergänzen (am einfachsten den nächstliegenden kopieren), `python fabric/tools/versions.py docs` ausführen, Code anpassen, testen.

## Abläufe auf GitHub

| Datei | Auslöser | Was |
|---|---|---|
| `fabric-version-matrix.yml` | Änderung an Matrix, Skripten oder Tabellen, Pull Request, von Hand | prüft JSON, Pflichtangaben, Java-Zuordnung, Loader, API, Gradle und die Projektordner, und ob die Tabellen dazu passen |
| `fabric-build.yml` | Push auf `fabric/**`, Pull Request, von Hand | lässt die Unit-Tests laufen, baut je Version eine JAR, prüft sie mit `check_jar.py` und lässt die Spieltests auf einem Server laufen |
| `fabric-test.yml` | Push mit Änderungen am Quellcode, Pull Request, von Hand | prüft zuerst alle Ressourcen mit `check_resources.py`, startet dann je Version den echten Client, einmal aus dem Quellcode und einmal mit der fertigen JAR, dazu die fertige JAR in jeder Version aus `compatible_releases`, und bewahrt die Bildschirmfotos auf |
| `fabric-release.yml` | Tag `fabric-v…`, von Hand | baut und testet alle Versionen mit `supported` noch einmal und legt danach einen internen Release-Entwurf mit Prüfsummen an. Ihn sehen nur Personen mit Schreibrechten, bis ihn jemand von Hand veröffentlicht |
| `fabric-upstream-check.yml` | täglich, von Hand | sucht neue Änderungen der Forge-Version und hält sie in einem Issue fest, siehe unten |
| `check-minecraft-versions.yml` | täglich, von Hand | sucht neue Minecraft-Versionen, siehe unten |
| `update-fabric-dependencies.yml` | wöchentlich, von Hand | hebt Fabric Loader und Fabric API an und öffnet einen Pull Request, wenn danach alles baut und alle Tests bestehen |

Die Abläufe der Forge-Version heißen `main.yml` (Push auf `master`), `branch.yml` (Push auf jeden anderen Zweig, also auch auf `fabric/**`), `pioneer.yml` und `release.yml` (beide von Hand). Sie bleiben unverändert. Änderungen nur am Forge-Code unter `src/` starten keinen Fabric-Ablauf: Der Port hat eigene Kopien der Ressourcen unter `fabric/common` und liest nichts aus `src/`.

### Artefakte und Fehler

- **JARs:** `ImmersiveRailroading-Fabric-<Minecraft>` je Version, 14 Tage. Im Release heißen die Dateien `ImmersiveRailroading-Fabric-<Mod>-mc<Minecraft>.jar`. Fehlt dort eine unterstützte Version, bricht der Release ab.
- **Bilder und Logs:** `screenshots-<Minecraft>` nach jedem Client-Durchlauf, `logs-<Minecraft>` nach einem fehlgeschlagenen Build.
- **Fehler:** Die ersten Fehlermeldungen stehen oben auf der Seite des Laufs (`annotate.sh`), fehlgeschlagene Tests zuerst.

### Was noch kein Test prüft

Das Netzwerkspiel mit zwei Clients und der eigenständige Server laufen nur auf einem eigenen Rechner (`runHostTest`, `runFinishedServer`), ebenso der Lauftest im Zug (`runWalkTest`), weil er eine flüssige Bildrate braucht. Klang und Spielgefühl prüft niemand automatisch.

### Sicherheit

Alle Fabric-Abläufe lesen nur. Schreibrechte haben einzig der Release-Entwurf, die beiden Abläufe, die Pull Requests vorbereiten, und das Issue zum Forge-Abgleich. Eigene Schlüssel braucht keiner. Pull Requests aus Forks laufen über `pull_request` ohne Schreibrechte und dürfen den Gradle-Cache nur lesen.

Eine fehlgeschlagene Version bricht die anderen nicht ab. Versionen mit `"build": "failing"` werden gebaut und gezeigt, machen den Gesamtlauf aber nicht rot. JARs gibt es als Artefakt nur, wenn JAR-Prüfung und Spieltests bestanden sind.

### Was nach einer Änderung gebaut wird

`versions.py ci --since COMMIT` vergleicht die geänderten Dateien:

- `fabric/common`: alle Ziele
- `fabric/src`: nur die Versionen, für die sich nach Auswertung der Stonecutter-Bedingungen etwas ändert. Eine Änderung in einem Block `//? if <1.20 {` baut also nur die Versionen vor 1.20
- `fabric/versions/<Version>/src`: nur diese Version
- `fabric/legacy`: nur 1.12.2
- Dateien unter `fabric/src/main/java`, die kein Minecraft kennen: auch 1.12.2, sofern `fabric/legacy` keine eigene Fassung hat
- `version-matrix.json`: nur Ziele, deren Einstellungen anders sind; Status und Testergebnisse zählen nicht
- Gradle-Dateien: alle Ziele ab 1.14.4, der Gradle-Wrapper und die Lizenzen auch 1.12.2
- Dokumentation: nichts

### Prüfung der JAR

Die Unit-Tests (`fabric/common/src/test`, Aufruf `gradlew :1.21.1:test`) prüfen Berechnungen, die kein laufendes Spiel brauchen: Kurven, Zugkräfte, Geometrie und das Lesen von Zahlen und Ausdrücken. Sie sind für alle Versionen dieselben.

`check_jar.py` prüft Lizenzdateien, Ressourcen, die Minecraft-Versionen (nur geprüfte), Java-Version, Startklassen, Mixins und mitgelieferte Bibliotheken. Außerdem darf keine Klasse eine neuere Java-Version verlangen, als das Spiel hat, und keine auf Forge verweisen.

### Neue Minecraft-Versionen

Der tägliche Ablauf unterscheidet Patch, neue Unterversion und neue Jahresversion. Sobald Fabric API dafür verfügbar ist, legt er einen Zweig mit einem vorbereiteten Ziel an, baut dort den unveränderten Code der nächstliegenden Version und öffnet einen Pull Request mit Bericht, Java-Anforderung und Aufgabenliste. Bei einem Patch ist das Ergebnis dieses Probelaufs die Grundlage dafür, ob das vorhandene Ziel reicht. Das vorbereitete Ziel bleibt `in-development`; in die Entwicklung kommt es erst, wenn jemand den Pull Request annimmt.

### Neue Änderungen der Forge-Version

`fabric/tools/upstream.py check` vergleicht das Forge-Repository mit dem zuletzt geprüften Stand in `fabric/upstream-sync.json`. Der Bericht nennt neue Commits, Zweige, Tags und Releases, ordnet die betroffenen Dateien nach Bereichen und zeigt die passenden Dateien im Port. Der Ablauf schreibt ihn in ein einziges Issue mit dem Label `upstream-sync` und überschreibt es, wenn weitere Änderungen dazukommen. Er übernimmt nichts, lädt nichts hoch und darf am Quellcode nichts ändern. Sind Issues im Repository abgeschaltet, steht der Bericht nur in der Zusammenfassung des Laufs, und der Lauf zeigt eine Warnung. Wie es danach weitergeht, beschreibt [`UPSTREAM_SYNC.md`](UPSTREAM_SYNC.md).

## Voraussetzungen in den Einstellungen des Repositorys

1. Unter *Actions* müssen Abläufe erlaubt sein. In einem Fork sind sie anfangs abgeschaltet.
2. Damit die Abläufe Pull Requests öffnen dürfen: *Settings → Actions → General → Allow GitHub Actions to create and approve pull requests*. Ohne diese Erlaubnis wird stattdessen ein Issue angelegt, sofern Issues eingeschaltet sind.
3. Zeitpläne und der Knopf „Run workflow“ funktionieren nur für Dateien, die auch auf dem Standardzweig liegen. Das ist `master`. Dort liegen bisher nur die Abläufe des Forge-Projekts (Stand 01.01.2027), deshalb laufen `check-minecraft-versions.yml`, `update-fabric-dependencies.yml` und `fabric-upstream-check.yml` noch nicht nach Zeitplan. Entweder kommen diese Dateien auch nach `master` (mit `fabric-build.yml`, das die beiden ersten aufrufen), oder `fabric/multiversion` wird der Standardzweig. Skripte und Daten lesen die Abläufe in beiden Fällen aus `fabric/multiversion`.
4. Für das Issue von `fabric-upstream-check.yml` müssen Issues eingeschaltet sein: *Settings → General → Features → Issues*. In diesem Repository sind sie abgeschaltet (Stand 01.01.2027).

Geheime Schlüssel sind nicht nötig. Modrinth und CurseForge sind nicht angebunden.

## Eine Version veröffentlichen

1. Testergebnisse in `version-matrix.json` eintragen, `status` auf `supported` setzen, `versions.py docs` ausführen.
2. `mod_version` erhöhen.
3. Tag `fabric-v<Version>` anlegen und hochladen. Enthält der Name `alpha`, `beta` oder `rc`, wird es eine Vorabversion.

## Wenn etwas fehlschlägt

- Die ersten Fehler stehen als Hinweis oben auf der Seite des Laufs, das ganze Log im Artefakt `logs-<Version>` oder `screenshots-<Version>`.
- „The game did not finish in time“ im Test des Clients: `fabric/tools/watch_client.sh` hat das Spiel nach 30 Minuten beendet. Worauf es gewartet hat, steht unter „Waiting here“ oben im Lauf.
- „is out of date“ bei der Prüfung der Matrix: `python fabric/tools/versions.py docs` ausführen und das Ergebnis mit einchecken.
- Fehlgeschlagene Downloads von Mojang oder Maven: den Lauf für die betroffene Version wiederholen.
- Fehler beim Start durch Mixins findet `gradlew :<Version>:runMixinTest -Pmc=<Version>` in wenigen Sekunden.

## Dasselbe auf dem eigenen Rechner

```
cd fabric
gradlew :1.20.1:collectJar -Pmc=1.20.1
python tools/check_jar.py build/libs/ImmersiveRailroading-Fabric-1.20.1.jar 1.20.1 17
gradlew :1.20.1:runGametest -Pmc=1.20.1
gradlew :1.20.1:runClientTest -Pmc=1.20.1
gradlew :1.20.1:runFinishedJar -Pmc=1.20.1
```

Für 1.12.2 heißt es statt `:1.20.1:` und `-Pmc=1.20.1` einfach `-p legacy`:

```
gradlew -p legacy :collectJar
python tools/check_jar.py legacy/build/libs/ImmersiveRailroading-Fabric-1.12.2.jar 1.12.2 8
gradlew -p legacy :runGametest
gradlew -p legacy :runFinishedJar
```

## Besonderheiten von 1.12.2

- Das Projekt übersetzt `fabric/common` und alle Klassen aus `fabric/src/main/java`, in denen Minecraft nicht vorkommt. Alles Übrige steht unter `fabric/legacy/src/main/java`, mit den Namen von Legacy Yarn statt denen von Mojang.
- Die fertige JAR läuft auf Java 8. Loader und Legacy Fabric API verlangen nichts Neueres.
- `runGametest` und `runFinishedJar` spielen mit der fertigen JAR. Einen Durchlauf aus dem Quellcode (`runClientTest`) gibt es nicht.
- Legacy Fabric meldet das Entladen einer Welt bei jedem Speichern. Darauf darf sich nichts verlassen, `UMCFabric` räumt deshalb erst auf, wenn der Server steht.

## Besonderheiten vor 1.17

- Klassen, die dort völlig anders aussehen (Grafik ohne Shader, Energie, Verwaltung der Entities), liegen in `fabric/src/before1.17/java` und ersetzen die gleichnamigen aus `fabric/src/main/java`. Änderungen daran bauen nur diese Versionen neu.
- Das Spiel und die Fabric API haben dort noch keine Spieltests. `fabric/src/before1.17/gametest` enthält einen eigenen kleinen Läufer für dieselben Tests. `runGametest` startet dafür die fertige JAR in einem Client auf der Java-Version des Spiels.
- Einem reinen Server fehlen dort viele Methoden gemeinsamer Klassen, die beim Übersetzen vorhanden sind. `checkServerSide` (`fabric/tools/ClientOnly.java`) sucht nach solchen Aufrufen und läuft vor `collectJar`.
- Vor 1.16 gibt es in der Fabric API weder Schnittstellen für Lager noch für Fenster und Maus. Der Ersatz liegt in `fabric/src/before1.16/java`: Gegenstände laufen über die Behälter von Minecraft (Trichter usw.), Flüssigkeiten nur zwischen Blöcken dieser Mod und über Eimer.
- 1.14.4 zeichnet noch alles direkt mit OpenGL. `fabric/src/before1.15/java` enthält dafür kleine Ersatzklassen (`PoseStack`, `RenderType`, `GuiGraphics`), Texte und Gegenstände laufen in allen Versionen über `Batches`.
- 1.14.4 beendet sich unter Windows auch ohne diese Mod mit dem Fehlercode 0xC0000409. Nur dafür entscheidet das Ergebnis im Protokoll (`TestedClient` in `build.gradle.kts`).
- Ab 1.21.2 lädt das Spiel Rezepte, bevor die Tags feststehen. `MixinMappedRegistry` merkt sich deshalb den Inhalt der Tags für `MixinRecipePreparation`.
- Ab 1.21.4 gibt es für jeden Gegenstand eine eigene Datei unter `items/`, `ItemRender` erzeugt sie. Shader holt sich die Mod über die Klasse `Shaders`.
- `runClientTest` ist dort nicht verlässlich: LWJGL 3.2.2 stürzt auf Java 21 mit beschädigtem Speicher ab. `runFinishedJar` spielt denselben Durchlauf auf Java 8.
