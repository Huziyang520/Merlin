### 1.5.1 (2026-12-26)

- `EvolutionRule` gains an optional transmutation target list: when set, transmutation picks only from those enchantments instead of the whole registry. Existing constructors and behaviour are unchanged.

### 1.4.8 (2026-12-22)

- New `MerlinApi.visual()` API: configurable animated colour gradient for enchantment names, animated coloured glint for selected items, and an optional recolour of the vanilla glint. All switches appear in the client configuration screen.
- New `MerlinApi.projectileBlocks()` API: a server-side callback for projectiles that hit a block, plus a placement helper that follows vanilla block-placement rules.
- Client configuration layout version 4 adds the enchantment name and glint sections.
- `ProjectileBlockHitApi.placeBlock` no longer swings the hand and checks spectator/build-height/interaction permissions first; item consumption stays vanilla (one item in survival, none in creative).

### 1.4.1 (2026-12-11)

- Shipped for 1.20.1 (Forge), 1.21.1 (NeoForge), 26.1 - 26.2 (NeoForge, Fabric) and 26.3 (NeoForge, Fabric).
- The library starts on 26.2 again: Minecraft moved the advancement trigger and predicate classes into new packages, and the custom criterion trigger was linked against the old names, which made 26.2 fail during startup. The trigger, its registration and the award calls now go through one facade that picks the implementation matching the running game.
- New public API for dependants: `LootApi#registerEnchantedBook` drops a book holding one named enchantment from the tables you list, for enchantments that should be a treasure find rather than a random-pool roll.
- The 26.1 - 26.2 jars no longer ship the compile-time stubs of the moved vanilla packages. A stub shadowing `MinMaxBounds$Ints` made the game fail while bootstrapping, before any mod code ran.

### 1.4.0 (2026-12-05)

- Shipped for 1.20.1 (Forge), 1.21.1 (NeoForge), 26.1 - 26.2 (NeoForge, Fabric) and 26.3 (NeoForge, Fabric).
- New public APIs for dependants: advancement registration with custom triggers, combat helpers (arrow-shot and knockback utilities), player-death and drop-capture hooks, cooldown and effect-record helpers, trade registration, and pinyin text matching.
- Damage-modifying enchantments now work on NeoForge: the damage is applied through the loader's damage container instead of the ignored call argument.
- The library no longer registers a join notice of its own; mods keep their own notices and the notice screen can still switch them.
- The config backend is adopted only once the config port has loaded, so edited values take effect on the next launch.
- The 1.21.1 settings screen draws the vanilla container slot sprite again, and every target jar ships the LICENSE file.
- The 26.1 - 26.2, 1.21.1 and 1.20.1 lines are brought up to the 26.3 baseline.

### 1.3.1 (2026-11-21)

- Shipped for 1.20.1 (Forge), 26.1 - 26.2 (NeoForge, Fabric) and 26.3 (NeoForge, Fabric).
- New public APIs for dependants: enchanting power scanning, enchantment name and text styling, compat registration, and the evolution rule registry.
- Enchantment name styling is stable within a frame, so mods that match enchantment names against tooltip lines no longer miss them intermittently.
- On 1.20.1 the settings screen is the NeoForge configuration screen (Neo Configuration Screen Port); Cloth Config is no longer used or required.
- On 1.20.1 projectile hits from tridents run the hit hooks again.
- The missing-config-screen notice no longer points at a screen the library does not ship.
