# Swift Vein

Fabric mod for Minecraft 26.3. Sneak while mining an ore to break the whole connected vein at once.

- Works on any ore in the `c:ores` tag (vanilla and modded ores). Iron Ore and Deepslate Iron Ore count as one vein.
- The whole vein breaks in the same tick, through the game's own block-breaking for players: tool wear per block, Fortune / Silk Touch, hunger, stats and claim/protection mods all work as if you mined each block.
- Drops and experience are gathered at your feet.
- Stops before your tool breaks. Server-side: clients don't need it.

Config: `config/swiftvein.json` (`maxBlocks`, `requireSneak`, `gatherDrops`, `keepDurability`, `inCreative`).

License: MIT.
