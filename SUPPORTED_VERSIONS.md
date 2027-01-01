# Unterstützte Minecraft-Versionen

Hier stehen nur Versionen, deren JAR gebaut und im Spiel getestet ist. Den Fortschritt aller geplanten Versionen zeigt
[`PORTING_STATUS.md`](PORTING_STATUS.md). Die Tabelle entsteht mit `python fabric/tools/versions.py docs` aus
[`fabric/version-matrix.json`](fabric/version-matrix.json).

| Minecraft | Loader | Java | Fabric API | Build | Tests | Bekannte Probleme |
|---|---|---:|---|---|---|---|
| 26.4.1 (auch geprüft: 26.4) | Fabric ab 0.16.10 | 25 | ab 0.169.4 | bestanden | Spieltests bestanden, Client bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden | Startprogramme ohne die Java-Option -XX:StackShadowPages=32 des offiziellen Launchers: wie bei 26.3 kann Minecraft auf manchen Grafikkarten beim Laden abstürzen, auch ohne diese Mod |
| 26.3 | Fabric ab 0.16.10 | 25 | ab 0.170.0 | bestanden | Spieltests bestanden, Client bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden | Startprogramme ohne die Java-Option -XX:StackShadowPages=32 des offiziellen Launchers: Minecraft 26.3 stürzt auf manchen Grafikkarten beim Laden ab, auch ohne diese Mod |
| 26.1 (auch geprüft: 26.1.1, 26.1.2) | Fabric ab 0.16.10 | 25 | ab 0.145.1 | bestanden | Spieltests bestanden, Client bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden | Mit Sodium 0.8.7 und Shadern stürzt das Spiel ab (Fehler in Sodium), ab Sodium 0.8.9 nicht mehr |
| 1.21.11 | Fabric ab 0.16.10 | 21 | ab 0.141.7 | bestanden | Spieltests bestanden, Client bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden | keine |
| 1.21.4 | Fabric ab 0.16.10 | 21 | ab 0.119.4 | bestanden | Spieltests bestanden, Client bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden | keine |
| 1.21.1 (auch geprüft: 1.21) | Fabric ab 0.16.10 | 21 | ab 0.102.0 | bestanden | Spieltests bestanden, Client bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden | keine |
| 1.20.1 (auch geprüft: 1.20) | Fabric ab 0.16.10 | 17 | ab 0.83.0 | bestanden | Spieltests bestanden, Client bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden | keine |
| 1.19.4 | Fabric ab 0.16.10 | 17 | ab 0.87.0 | bestanden | Spieltests bestanden, Client bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden | keine |
| 1.18.2 | Fabric ab 0.16.10 | 17 | ab 0.77.0 | bestanden | Spieltests bestanden, Client bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden | keine |
| 1.17.1 | Fabric ab 0.16.10 | 16 | ab 0.46.1 | bestanden | Spieltests bestanden, Client bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden | keine |
| 1.16.5 | Fabric ab 0.16.10 | 8 | ab 0.42.0 | bestanden | Spieltests bestanden, Client bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden | keine |
| 1.14.4 | Fabric ab 0.16.10 | 8 | ab 0.28.5 | bestanden | Spieltests bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden, Client bestanden | Tanks anderer Mods werden nicht erkannt, da Fabric vor 1.16 keine gemeinsame Schnittstelle für Flüssigkeiten hat. Eimer und die Tanks dieser Mod funktionieren.; Rechte lassen sich nicht über Rechte-Mods vergeben, es zählt der Operator-Status.; Unter Windows endet das Spiel nach dem Schließen mit dem Fehlercode 0xC0000409. Das passiert auch ohne diese Mod, die Welt ist dann schon gespeichert. |
| 1.12.2 | Legacy Fabric ab 0.16.10 | 8 | ab 1.13.5 | bestanden | Spieltests bestanden, fertige JAR bestanden, eigener Server bestanden, zwei Clients bestanden | Strom und Flüssigkeiten lassen sich nur zwischen Blöcken dieser Mod austauschen, da es für Legacy Fabric keine gemeinsame Schnittstelle mit anderen Mods gibt. Eimer funktionieren.; Flüssigkeiten sind nur Wasser und Lava, da andere Mods für 1.12.2 keine anmelden können. |
