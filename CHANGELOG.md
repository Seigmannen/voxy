# Changelog

## Unreleased

### Changed
- Updated to Minecraft 26.4.1 (Fabric Loader 0.20.1, Fabric API 0.170.0, Sodium mc26.4-0.9.4, Gradle 9.9.4, Loom 1.20).
- World identity: since Minecraft 26.4 servers no longer send the world seed to clients.
  - Singleplayer and LAN host keep their existing LoD data (the seed is read from the integrated server and hashed as before).
  - **Multiplayer LoD data from 26.3 and earlier is not reused and has to be loaded again.** Old folders are left on disk and a line is logged when they are found.

### Added
- Optional per-world storage on multiplayer: when the server runs the `voxyworldid` mod, the world id it sends during configuration is used instead of seed 0, so different worlds on the same address no longer share LoD data. Without it, nothing changes.

### Fixed
- LoDs disappearing against a bright sky when a boat was in view with Improved Fog enabled (Minecraft 26.4's water mask pass left the blend equation set to MAX).
- `/voxy import world` importing almost nothing from worlds saved before 26.4. Chunks upgraded by Minecraft's biome retrogen (status `noise_biomes` with retrogen target `full`) are now imported, and the new lowercase `status` tag is read. The import also looks in the pre-26.1 region folders (`region`, `DIM-1`, `DIM1`) as a fallback, and logs which folder it reads, how many region files it found, and why chunks were skipped.

### Disabled for now
- Vivecraft and Nvidium integrations (no releases for Minecraft 26.4 yet).
- Iris integration only works with Iris below 1.12, which does not exist for 26.4.
