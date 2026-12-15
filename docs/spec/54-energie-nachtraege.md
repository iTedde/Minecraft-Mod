# 54 – Energie-Nachträge: Quarry-Schnellgang, verlustfreies Kabel, stapelbare Speicher-Items, Create-Addons

Nutzerwunsch 2026-12-15: „Quarry mehr als 50 MJ aufnehmen, Late game Kabel, das quasi kein Limit hat bei Strom, dafür
super teuer ist, Energy Crystal, Batterien und so stapeln soll gehen“ plus die Mods aus GitHub-Issue #6.
Alle drei Mechanik-Punkte sind **bewusste Abweichungen** vom Pack (Grundregel 1) und werden in `docs/abweichungen.md`
bzw. `docs/balancing.md` eingetragen.

Entschieden (Nutzer, 2026-12-15):

| Punkt | Entscheidung |
|---|---|
| Quarry | mehr Strom = schneller, bei etwa gleichen Kosten pro Block |
| Kabel | Verlust 0, kein Paketlimit (schmilzt nie), voll isoliert (kein Stromschlag) |
| Kabelrezept | **kein Iridium** (also auch kein Supraleiter); Glasfaser + **Wolframstahl** |
| Stapeln | nur bei gleichem Ladestand; ein Stapel > 1 wird weder geladen noch entladen |
| Issue #6 | alle sechs Create-Addons, soweit es sie für NeoForge 1.21.1 gibt |

Die Zahlen unten sind **Vorschläge** und brauchen die Freigabe des Nutzers.

## 1. Quarry-Schnellgang

### Ausgangslage (`spec/09` §Quarry)

- Abbau: 60 MJ zum Start jeder Kopfbewegung, Bewegung `2 + gespeichert/500` MJ je Tick (max. 32 MJ/t bei 15 000 MJ
  Speicher), Kopf `0,1 + verbraucht/200` Blöcke/Tick.
- Liegt das nächste Ziel direkt daneben (Normalfall in der Serpentine), braucht ein Block etwa 3 Ticks
  (Start-Tick + 1–2 Bewegungsticks) und rund 120 MJ. Damit ist die Quarry bei etwa **40–50 MJ/t** am Anschlag, egal
  wie viel Strom ankommt. Der Engpass ist die Zeit pro Block, nicht das Annahmelimit (500 MJ je Übertragung).

### Neu

1. Speicher **15 000 → 60 000 MJ**, Annahme je Übertragung beim Abbau **500 → 2 000 MJ** (Mindestempfang 30 MJ
   bleibt; Rahmenbau unverändert 25/100).
2. Die Bewegungsformel bleibt, wird aber bei 32 MJ/t gekappt (`min(2 + gespeichert/500, 32)`). Ohne diese Kappung
   würde der größere Speicher die Kopfbewegung bis 122 MJ/t verteuern, ohne dass es schneller wird.
3. **Schnellgang:** Erreicht der Kopf sein Ziel (`positionReached`) und sind danach noch **≥ 1 000 MJ** gespeichert,
   baut die Quarry **im selben Tick** weitere Ziele aus der Abbauliste ab, ohne Kopfbewegung:
   - je zusätzlichem Block **120 MJ** (≈ Kosten eines Normalblocks),
   - höchstens **16 zusätzliche Blöcke je Tick**,
   - nur solange nach dem Abzug noch ≥ 1 000 MJ gespeichert bleiben (Puffer, damit der Normalbetrieb weiterläuft),
   - der Kopf springt optisch auf das zuletzt abgebaute Ziel.
   Es gelten alle Regeln des normalen Abbaus (gesperrte Säulen, weiche Blöcke, Prüfung „darüber frei“, Ausgabe in
   Inventare/Rohre, Einsammeln der Items um den Kopf).
4. Ohne Überschuss (< 1 000 MJ gespeichert) arbeitet die Quarry exakt wie bisher.

Ergebnis: Mit genug Engines oder Power Convertern nimmt die Quarry bis etwa **600–700 MJ/t** auf und baut bis zu
17 Blöcke alle ~3 Ticks ab (etwa 110 Blöcke/s statt 7). Die Kosten pro Block bleiben ungefähr gleich.

Der Mining Well ist nicht betroffen.

## 2. Verlustfreies Kabel

Neue `CableType`-Stufe **`LOSSLESS`**, Block/Item `craft:lossless_cable`. Name: DE „Verlustfreies Kabel“,
EN „Lossless Cable“.

| Wert | Verlustfreies Kabel | zum Vergleich Glasfaser |
|---|---|---|
| Verlust EU/Block | **0** (im Netz intern 0,0001 wie jeder Leiter, `spec/01` §2; Paketverlust `floor` → 0) | 0,025 |
| Max. Paket | **unbegrenzt** (`Integer.MAX_VALUE`, schmilzt nie) | 512 |
| Isolation | 9001 (kein Stromschlag) | 9001 |
| Dicke | 6/16 | 4/16 |
| färbbar | ja (wie Glasfaser, Farbstoff bzw. Farbroller) | ja |
| Isolieren/Abisolieren, Bauschaum | wie Glasfaser (kein Isolieren, Bauschaum ja) | – |

Hinweis: Ein Netz aus diesem Kabel wird praktisch unbegrenzt groß (die Pfadsuche bricht erst nach `maxOutput / 0,0001`
Leitern ab). Das ist gewollt; die Verteilung zwischen den Senken ist dann gleichmäßig statt „näher bekommt mehr“.

**Rezept** (Werkbank, kein Iridium):

```
G W G
G E G      G = Glasfaserkabel, W = Wolframstahlplatte, E = Energiekristall (beliebiger Ladestand)
G W G
```

→ **4 verlustfreie Kabel**. Wolframstahl braucht Hochofen + Vakuumgefrierer (`spec/12`, Phase 8e.4), das Kabel ist
also klar spätes Spiel.

Textur: eigene, im Stil des Glasfaserkabels (dunkelgrau/violett). EMI, Herkunft (`spec/24`), Wiki-Steckbrief.

## 3. Stapelbare Speicher-Items

Betroffen (alle `BatteryItem` und Unterklassen):

| Item | bisher | neu |
|---|---|---|
| RE-Batterie | leer 16, geladen 1 | **16** in jedem Ladestand |
| Energiekristall | 1 | **16** |
| Lapotronkristall | 1 | **16** |
| GT-Lithium-Akku | 1 | **16** |

Nicht betroffen: Elektrowerkzeuge, Rüstung, LapPacks/Batpacks (Rüstungsteile, bleiben 1), Einweg-Batterie (bleibt wie
sie ist), MFFS-Kraftfeldkristall.

Regeln:
1. Gestapelt wird nach Vanilla-Regel nur bei identischen Daten, also bei **genau gleichem Ladestand** (z. B. alle leer
   oder alle voll). Teilgeladene mit unterschiedlicher Ladung stapeln nicht.
2. **Ein Stapel mit mehr als 1 Stück wird weder geladen noch entladen** – an zentraler Stelle in `ElectricItems.charge`
   / `discharge` (Rückgabe 0). Das gilt überall: Speicherblöcke, Maschinen-Batterieslot, ChargePads, Rüstungs-Laden,
   Rechtsklick-Entladen der RE-Batterie, Power Converters usw.
3. Ladeanzeige (Balken, Tooltip, HUD) zeigt die Ladung **eines** Stücks.
4. Rezepte, die eine Batterie/einen Kristall als Zutat nutzen, verbrauchen wie immer 1 Stück; der Ladestand wird wie
   bisher übertragen.
5. Die bisherige Sonderregel der RE-Batterie (geladen → `MAX_STACK_SIZE` 1) entfällt.

## 4. Create-Addons aus Issue #6

Ins nächste Paket (Manifest per CurseForge-ID), soweit für **NeoForge 1.21.1** und zur Create-Version des Pakets
passend: Create: Power Grid, Create: Extra Gauges, Create: Slice & Dice, Create: Central Kitchen (braucht Farmer's
Delight, ist im Paket), Create Radars, Create: Let It Walk. Verfügbarkeit und Abhängigkeiten werden beim Paketbau
geprüft; was es nicht gibt, wird im Status notiert. Dauerhaft ausgeschlossene Mods bleiben draußen.

## 5. Teilpakete

| Teil | Inhalt |
|---|---|
| 54.0 | diese Spezifikation |
| 54.1 | Quarry-Schnellgang + GameTest |
| 54.2 | Verlustfreies Kabel (Typ, Modell/Textur, Rezept, Lang) + GameTest |
| 54.3 | Stapelbare Speicher-Items + GameTest |
| 54.4 | EMI, Herkunft, Wiki, `abweichungen.md`/`balancing.md`, Testplan; Craft 1.3.2 |
| 54.5 | Paket 1.3.4 mit Craft 1.3.2 und den Create-Addons aus Issue #6 |
