# Beyonders

A Paper plugin (1.21.8, Java 21) inspired by *Lord of the Mysteries*. It has all 22 pathways, each with Sequences 9 to 0. Every Sequence has its own passive and its own ability, with particles and display entities.

## Features

- **22 pathways × 10 Sequences = 220 abilities.** Each Sequence has a passive (effects, attributes or special flags such as dodge, lifesteal, fire immunity or cheating death).
- **Potions and formulas.** Formulas drop from chests and mobs. Each potion needs a main ingredient (an essence, or a Beyonder Characteristic) plus supplementary items. You brew it by right-clicking a full water cauldron.
- **Digestion through acting.** Every pathway has its own way of "acting", such as travelling, killing undead, brewing, trading or taking damage. A potion has to be fully digested before you can safely drink the next one.
- **Sanity and losing control.** Using more spirituality than you have, drinking too early, or casting high Sequence abilities drains sanity. At 0 you lose control.
- **PvP death drops one Sequence** and the victim's Beyonder Characteristic. There's a farm-protection timer so the same player can't be killed over and over for it.
- **Unique Sequence 0.** Each pathway's Sequence 0 can only be held by one player at a time (configurable).
- **Optional hotkeys.** F casts the selected slot, and Sneak + F cycles through slots. Turn them on with `/beyonder keys`.

## Pathways

Fool · Door · Error · Visionary · Sun · Tyrant · White Tower · Hanged Man · Darkness · Death · Twilight Giant · Demoness · Red Priest · Hermit · Paragon · Wheel of Fortune · Mother · Moon · Abyss · Chained · Black Emperor · Justiciar

Use `/beyonder pathways` in game to browse every Sequence, passive and ability.

## Commands

| Command | What it does |
|---|---|
| `/beyonder` | Main menu: your Sequences and ability slots |
| `/beyonder pathways` | Browse all 22 pathways |
| `/beyonder info` | Your pathway, Sequence, digestion, sanity |
| `/beyonder trust <player>` / `untrust` / `trusted` | Allies your abilities won't hit |
| `/beyonder keys` | Toggle F / Sneak+F hotkeys |
| `/a1` … `/a5` | Cast ability slot 1–5 |

Admin commands need `beyonders.admin` (op by default):

| Command | What it does |
|---|---|
| `/beyonder set <player> <pathway> <seq>` | Set someone's pathway and Sequence |
| `/beyonder clear <player>` | Make someone ordinary again |
| `/beyonder give <player> <formula\|potion\|essence\|characteristic> <pathway> <seq>` | Give items |
| `/beyonder digest <player> <percent>` | Set digestion % |
| `/beyonder sanity <player> <0-100>` | Set sanity |
| `/beyonder cd [player]` | Reset cooldowns and refill spirituality |
| `/beyonder reload` | Reload config |

Pathway ids are lowercase with no spaces: `fool`, `door`, `error`, `visionary`, `sun`, `tyrant`, `whitetower`, `hangedman`, `darkness`, `death`, `twilightgiant`, `demoness`, `redpriest`, `hermit`, `paragon`, `wheeloffortune`, `mother`, `moon`, `abyss`, `chained`, `blackemperor`, `justiciar`.

## Config

See `src/main/resources/config.yml` (copied to `plugins/Beyonders/config.yml` on first start). It covers PvP death rules, losing control, unique Sequence 0, digestion speed, loot and drop chances, and the action bar HUD.

## Building

```
./gradlew build
```

On Windows, use `gradlew.bat build`. The jar ends up in `build/libs/Beyonders-1.0.0.jar`. Drop it into your server's `plugins` folder. You need Paper 1.21.8 or newer and Java 21.
