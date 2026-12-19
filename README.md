Voxy is an LoD rendering mod for minecraft
## Upgrading from Minecraft 26.3 to 26.4

Voxy stores LoD data per world in a folder whose name is derived from the world's (hashed) biome seed and dimension.

- **Singleplayer and LAN host:** your existing LoD data is kept. Voxy reads the seed from the integrated server and uses the same value as before.
- **Multiplayer:** since Minecraft 26.4 servers no longer send the seed to clients, so Voxy cannot find LoD data that was saved with 26.3 and earlier. The LoDs for a server have to be loaded again. The old folders under `.voxy/saves/<server>` are left untouched (Voxy logs a line when it finds them) and can be deleted.
- **Several worlds on one server address:** without the seed, all worlds behind the same address share one LoD storage. Install the optional server-side mod `voxyworldid` on the server: it sends a per-world id (a hash of the seed and level name, never the seed itself) and Voxy then keeps each world's LoDs apart. Servers without it behave as described above.
