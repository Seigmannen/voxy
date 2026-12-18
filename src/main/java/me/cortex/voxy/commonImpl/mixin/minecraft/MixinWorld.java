package me.cortex.voxy.commonImpl.mixin.minecraft;

import me.cortex.voxy.commonImpl.IWorldGetIdentifier;
import me.cortex.voxy.commonImpl.WorldIdentifier;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.WritableLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Level.class)
public class MixinWorld implements IWorldGetIdentifier {
    @Unique private ResourceKey<Level> voxy$key;
    @Unique private ResourceKey<DimensionType> voxy$dimension;
    @Unique private volatile WorldIdentifier identifier;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void voxy$captureIdentity(WritableLevelData properties,
                                      ResourceKey<Level> key,
                                      RegistryAccess registryManager,
                                      Holder<DimensionType> dimensionEntry,
                                      boolean isClient,
                                      int maxChainedNeighborUpdates,
                                      CallbackInfo ci) {
        this.voxy$key = key;
        this.voxy$dimension = dimensionEntry == null?null:dimensionEntry.unwrapKey().orElse(null);
    }

    /*
     * The identifier is created lazily on first use. Since MC 26.4 the Level constructor no longer
     * receives the (hashed) biome seed, and the server no longer sends it to clients. At construction
     * time a ServerLevel is also not fully initialised yet, so the seed is resolved here instead.
     * See WorldIdentifier.resolveBiomeSeed for which seed each kind of level gets.
     */
    @Override
    public WorldIdentifier voxy$getIdentifier() {
        var id = this.identifier;
        if (id == null && this.voxy$key != null) {
            long seed = WorldIdentifier.resolveBiomeSeed((Level)(Object)this);
            id = this.identifier = new WorldIdentifier(this.voxy$key, seed, this.voxy$dimension);
        }
        return id;
    }
}
