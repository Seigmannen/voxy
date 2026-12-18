package me.cortex.voxy.client.core.gl;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.backend.opengl.GlDevice;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import com.mojang.renderpearl.frontend.FrontendGpuDevice;

//Since MC 26.4 GlStateManager is no longer static, it is owned by the GlDevice backend
public final class VanillaGlState {
    private VanillaGlState() {}

    public static GlStateManager get() {
        return ((GlDevice) ((FrontendGpuDevice) RenderSystem.getDevice()).backend).stateManager();
    }
}
