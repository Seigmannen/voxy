package me.cortex.voxy.client.mixin.minecraft;

import me.cortex.voxy.client.DebugEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.core.WritableRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//Since MC 26.4 debug screen entries are a registry, register ours alongside vanilla's
@Mixin(DebugScreenEntries.class)
public class MixinDebugScreenEntries {
    @Inject(method = "bootstrap", at = @At("TAIL"))
    private static void voxy$registerEntries(WritableRegistry<DebugScreenEntry> registry, CallbackInfo ci) {
        DebugEntries.register(registry);
    }
}
