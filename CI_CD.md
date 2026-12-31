# GitHub Actions für den Fabric-Port

Alle Abläufe richten sich nach `fabric/versions.json`. Diese Datei wird von Hand gepflegt und sagt, wie weit der Port jeder Minecraft-Version ist. Kein Ablauf setzt eine Version von allein auf „unterstützt“.

| Datei | Wann | Was |
|---|---|---|
| `validate-version-matrix.yml` | Änderung an den Versionslisten | prüft ohne Netz, dass `versions.json`, `version-matrix.json`, `stonecutter.properties.toml` und `SUPPORTED_VERSIONS.md` zusammenpassen |
| `build-fabric.yml` | Push auf `fabric/**`, Pull Request, von Hand | baut je Version eine JAR, prüft sie mit `check_jar.py` und lässt die Spieltests laufen |
| `test-fabric.yml` | Push mit Änderungen am Quellcode, von Hand | startet je Version den echten Client auf einem virtuellen Bildschirm und bewahrt die Bildschirmfotos auf |
| `release-fabric.yml` | Tag `fabric-v…`, von Hand | baut und veröffentlicht die JARs der Versionen mit Status „Tests passed“ oder „Fully supported“ als GitHub Release mit Prüfsummen |
| `check-minecraft-versions.yml` | täglich, von Hand | sucht neue stabile Minecraft-Versionen, trägt sie als „Not started“ ein und öffnet dafür einen Pull Request oder ein Issue |
| `update-fabric-dependencies.yml` | wöchentlich, von Hand | hebt Fabric Loader und Fabric API an und öffnet einen Pull Request, wenn danach alles baut und die Tests bestehen |

Die übrigen Dateien in `.github/workflows` gehören zum Forge-Projekt und sind unverändert.

## Welche Versionen gebaut werden

`fabric/tools/versions.py ci` erzeugt die Liste. Bei einem Push zählen nur die geänderten Dateien: reine Dokumentation baut nichts, eine Änderung unter `fabric/legacy` nur die 1.12.2, alles andere alle übrigen Versionen. Eine fehlgeschlagene Version bricht die anderen nicht ab, der Gesamtlauf gilt trotzdem als fehlgeschlagen. Fertige JARs gibt es als Artefakt nur, wenn JAR-Prüfung und Spieltests bestanden sind.

## Voraussetzungen in den Einstellungen des Repositorys

1. Unter *Actions* müssen Abläufe erlaubt sein. In einem Fork sind sie anfangs abgeschaltet.
2. Damit die Abläufe Pull Requests öffnen dürfen: *Settings → Actions → General → Allow GitHub Actions to create and approve pull requests*. Ohne diese Erlaubnis wird stattdessen ein Issue angelegt, sofern Issues eingeschaltet sind.
3. Zeitpläne und der Knopf „Run workflow“ funktionieren nur für Dateien, die auch auf dem Standardzweig (`master`) liegen.

Geheime Schlüssel sind nicht nötig. Modrinth und CurseForge sind nicht angebunden.

## Eine Version veröffentlichen

1. Status in `fabric/versions.json` setzen, wenn die Tests gelaufen sind, danach `python fabric/tools/versions.py update`.
2. `mod.version` in `fabric/stonecutter.properties.toml` erhöhen.
3. Tag `fabric-v<Version>` anlegen und hochladen. Enthält der Name `alpha`, `beta` oder `rc`, wird es eine Vorabversion.

## Dasselbe auf dem eigenen Rechner

```
cd fabric
gradlew :1.20.1:collectJar -Pmc=1.20.1
python tools/check_jar.py build/libs/ImmersiveRailroading-Fabric-1.20.1.jar 1.20.1 17
gradlew :1.20.1:runGametest -Pmc=1.20.1
gradlew :1.20.1:runClientTest -Pmc=1.20.1
```
