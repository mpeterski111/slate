package com.peter.slate.mixin.general.fullbright;

import com.peter.slate.general.fullbright.Fullbright;
import com.peter.slate.general.fullbright.FullbrightConfig;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapRenderStateExtractor.class)
public abstract class FullbrightMixin {
    @Shadow private boolean needsUpdate;
    @Unique private boolean slate$wasFullbright;

    @Inject(method = "extract", at = @At("HEAD"))
    private void slate$refreshAfterToggle(LightmapRenderState state, float partialTick, CallbackInfo ci) {
        boolean enabled = FullbrightConfig.get().enabled;
        if (enabled != slate$wasFullbright) {
            needsUpdate = true;
            slate$wasFullbright = enabled;
        }
    }

    @Inject(method = "extract", at = @At("RETURN"))
    private void slate$brightenLightmap(LightmapRenderState state, float partialTick, CallbackInfo ci) {
        Fullbright.apply(state, FullbrightConfig.get().enabled);
    }
}
