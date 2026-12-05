package dev.feks.trackstweaks.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.feks.trackstweaks.WheelScaleAccess;
import dev.ryanhcode.offroad.content.blocks.wheel_mount.WheelMountBlockEntity;
import dev.ryanhcode.offroad.content.blocks.wheel_mount.WheelMountRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Invisible plug support for the base Offroad wheel mount renderer (used when
 * Tracks+ is not re-routing the render to its adjustable renderer). Hides the
 * whole wheel mount visual when the plug flag is set.
 */
@Mixin(value = WheelMountRenderer.class, remap = false)
public abstract class WheelMountRendererMixin {

    @Inject(method = "renderSafe(Ldev/ryanhcode/offroad/content/blocks/wheel_mount/WheelMountBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void trackstweaks$hidePlug(WheelMountBlockEntity be, float partialTick,
                                       PoseStack ms, MultiBufferSource buffers,
                                       int light, int overlay, CallbackInfo ci) {
        if (be instanceof WheelScaleAccess access && access.trackstweaks$isWheelHidden()) {
            ci.cancel();
        }
    }
}
