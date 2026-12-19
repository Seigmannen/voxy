package me.cortex.voxy.client;

import me.cortex.voxy.client.compat.FlashbackCompat;
import me.cortex.voxy.client.config.VoxyConfig;
import me.cortex.voxy.client.core.RenderResourceReuse;
import me.cortex.voxy.client.mixin.sodium.AccessorSodiumWorldRenderer;
import me.cortex.voxy.common.Logger;
import me.cortex.voxy.common.StorageConfigUtil;
import me.cortex.voxy.common.config.ConfigBuildCtx;
import me.cortex.voxy.common.config.section.SectionStorage;
import me.cortex.voxy.common.config.section.SectionStorageConfig;
import me.cortex.voxy.commonImpl.ImportManager;
import me.cortex.voxy.commonImpl.VoxyInstance;
import me.cortex.voxy.commonImpl.WorldIdentifier;
import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

public class VoxyClientInstance extends VoxyInstance {
    private final Config config;
    private final Path basePath;
    private final boolean noIngestOverride;

    public VoxyClientInstance() {
        {
            var path = FlashbackCompat.getReplayStoragePath();
            this.noIngestOverride = path != null;
            if (path == null) {
                path = getBasePath();
            }
            var basePath = this.basePath = path.normalize();
            this.config = StorageConfigUtil.getCreateStorageConfig(Config.class, c->c.version==1&&c.sectionStorageConfig!=null, ()->DEFAULT_STORAGE_CONFIG, basePath);
        }
        super();
        this.updateDedicatedThreads();
    }

    @Override
    protected boolean shouldCreateInstance() {
        return !this.config.disabled;
    }

    @Override
    public void updateDedicatedThreads() {
        int target = VoxyConfig.CONFIG.serviceThreads;
        if (!VoxyConfig.CONFIG.dontUseSodiumBuilderThreads) {
            var swr = SodiumWorldRenderer.instanceNullable();
            if (swr != null) {
                var rsm = ((AccessorSodiumWorldRenderer) swr).getRenderSectionManager();
                if (rsm != null) {
                    this.setNumThreads(Math.max(1, target - rsm.getBuilder().getTotalThreadCount()));
                    return;
                }
            }
        }
        this.setNumThreads(target);
    }

    @Override
    protected ImportManager createImportManager() {
        return new ClientImportManager();
    }

    @Override
    protected SectionStorage createStorage(WorldIdentifier identifier) {
        this.logUnusedLegacyMultiplayerStorage();
        var ctx = new ConfigBuildCtx();
        ctx.setProperty(ConfigBuildCtx.BASE_SAVE_PATH, this.basePath.toString());
        ctx.setProperty(ConfigBuildCtx.WORLD_IDENTIFIER, identifier.getWorldId());
        ctx.setProperty(ConfigBuildCtx.PLAYER_UUID, Minecraft.getInstance().getUser().getProfileId().toString().replace(':','-'));
        ctx.pushPath(ConfigBuildCtx.DEFAULT_STORAGE_PATH);
        return this.config.sectionStorageConfig.build(ctx);
    }

    /*
     * Since MC 26.4 remote servers no longer send the (hashed) biome seed, so multiplayer worlds always use seed 0
     * (see WorldIdentifier.resolveBiomeSeed). Storage folders written by 26.3 are named after the old seed and
     * contain no metadata saying which dimension they belong to, so they cannot be matched and are not reused.
     * Log once per connection when such folders exist, so users know why their LoDs are being rebuilt.
     */
    private boolean checkedLegacyMultiplayerStorage = false;
    private synchronized void logUnusedLegacyMultiplayerStorage() {
        if (this.checkedLegacyMultiplayerStorage) return;
        this.checkedLegacyMultiplayerStorage = true;
        var mc = Minecraft.getInstance();
        if (mc.getSingleplayerServer() != null || mc.getConnection() == null || this.basePath == null) return;

        long seed = ServerWorldId.remoteBiomeSeed();
        Set<String> currentIds = new HashSet<>();
        for (var levelKey : mc.getConnection().levels()) {
            currentIds.add(new WorldIdentifier(levelKey, seed, null).getWorldId());
        }
        try (var dirs = Files.list(this.basePath)) {
            long unused = dirs.filter(dir -> Files.isDirectory(dir.resolve("storage")))
                    .filter(dir -> !currentIds.contains(dir.getFileName().toString()))
                    .count();
            if (unused != 0) {
                if (seed == 0L) {
                    Logger.info("Found " + unused + " existing LoD storage folder(s) in " + this.basePath + " that are not reused: since MC 26.4 servers no longer send the world seed, so multiplayer LoD data from older versions has to be loaded again");
                } else {
                    Logger.info("Found " + unused + " LoD storage folder(s) in " + this.basePath + " that belong to other worlds on this address (or to data from before the server sent a world id); they are not used for this world");
                }
            }
        } catch (IOException e) {
            Logger.warn("Could not check for old LoD storage in " + this.basePath + ": " + e);
        }
    }

    public Path getStorageBasePath() {
        return this.basePath;
    }

    @Override
    public boolean isIngestEnabled(WorldIdentifier worldId) {
        return (!this.noIngestOverride) && VoxyConfig.CONFIG.ingestEnabled;
    }

    @Override
    public void shutdown() {
        super.shutdown();
        //Free the render resources cache since the entire instance is freed
        RenderResourceReuse.clearResources();
    }

    private static class Config {
        public int version = 1;
        public boolean disabled = false;
        public SectionStorageConfig sectionStorageConfig;
    }

    private static final Config DEFAULT_STORAGE_CONFIG;
    static {
        var config = new Config();
        config.sectionStorageConfig = StorageConfigUtil.createDefaultSerializer();
        DEFAULT_STORAGE_CONFIG = config;
    }

    private static Path getBasePath() {
        Path basePath = Minecraft.getInstance().gameDirectory.toPath().resolve(".voxy").resolve("saves");
        var iserver = Minecraft.getInstance().getSingleplayerServer();
        if (iserver != null) {
            basePath = iserver.getWorldPath(LevelResource.ROOT).resolve("voxy");
        } else {
            var netHandle = Minecraft.getInstance().gameMode;
            if (netHandle == null) {
                Logger.error("Network handle null");
                basePath = basePath.resolve("UNKNOWN");
            } else {
                var info = netHandle.connection.getServerData();
                if (info == null) {
                    Logger.error("Server info null");
                    basePath = basePath.resolve("UNKNOWN");
                } else {
                    if (info.isRealm()) {
                        basePath = basePath.resolve("realms");
                    } else {
                        basePath = basePath.resolve(info.ip.replace(":", "_"));
                    }
                }
            }
        }
        return basePath.toAbsolutePath();
    }
}
