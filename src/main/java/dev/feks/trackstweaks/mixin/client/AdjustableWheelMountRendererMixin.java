package dev.feks.trackstweaks.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.feks.trackstweaks.WheelScaleAccess;
import dev.qwxon.tracks.content.blocks.wheel_mount.AdjustableWheelMountRenderer;
import dev.qwxon.tracks.mixin_interface.WheelMountOffsetAccess;
import dev.ryanhcode.offroad.content.blocks.wheel_mount.WheelMountBlockEntity;
import dev.ryanhcode.offroad.content.components.TireLike;
import dev.ryanhcode.offroad.index.OffroadDataComponents;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/**
 * Scales the rendered roadwheel model around its hub center and shifts the
 * hub vertically so the (enlarged / shrunken) wheel keeps touching the same
 * bottom tangent of the track belt. Purely visual.
 */
@Mixin(value = AdjustableWheelMountRenderer.class, remap = false)
public abstract class AdjustableWheelMountRendererMixin {

    @Unique
    private static final ThreadLocal<WheelMountBlockEntity> TRACKSTWEAKS$CURRENT = new ThreadLocal<>();

    @Inject(method = "renderSafe(Ldev/ryanhcode/offroad/content/blocks/wheel_mount/WheelMountBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void trackstweaks$capture(WheelMountBlockEntity be, float partialTick, PoseStack ms,
                                      MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        if (be instanceof WheelScaleAccess access && access.trackstweaks$isWheelHidden()) {
            // Invisible plug: the roadwheel (and its suspension) is not rendered,
            // but the mount still exists so the track belt is extended over it.
            TRACKSTWEAKS$CURRENT.remove();
            ci.cancel();
            return;
        }
        TRACKSTWEAKS$CURRENT.set(be);
    }

    @Inject(method = "renderSafe(Ldev/ryanhcode/offroad/content/blocks/wheel_mount/WheelMountBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("RETURN"), remap = false)
    private void trackstweaks$clear(CallbackInfo ci) {
        TRACKSTWEAKS$CURRENT.remove();
    }

    /**
     * Scale the tire model buffer around the model center. The tire model is the
     * last (9th) CachedBuffers.partial call in renderSafe, created fresh right
     * before being rendered, so scaling it here affects only the roadwheel.
     */
    @WrapOperation(method = "renderSafe(Ldev/ryanhcode/offroad/content/blocks/wheel_mount/WheelMountBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/createmod/catnip/render/CachedBuffers;partial(Ldev/engine_room/flywheel/lib/model/baked/PartialModel;Lnet/minecraft/world/level/block/state/BlockState;)Lnet/createmod/catnip/render/SuperByteBuffer;",
                    ordinal = 8),
            remap = false)
    private SuperByteBuffer trackstweaks$scaleTireModel(PartialModel model, BlockState state,
                                                        Operation<SuperByteBuffer> original) {
        SuperByteBuffer buffer = original.call(model, state);
        WheelMountBlockEntity be = TRACKSTWEAKS$CURRENT.get();
        if (be == null) {
            return buffer;
        }
        float scale = ((WheelScaleAccess) be).trackstweaks$getWheelScale();
        if (Math.abs(scale - 1.0f) < 1.0E-4f) {
            return buffer;
        }
        // Scale around the model center (models are authored inside a 1x1x1 cube).
        buffer.translate(0.5f, 0.5f, 0.5f);
        buffer.scale(scale, scale, scale);
        buffer.translateBack(0.5f, 0.5f, 0.5f);
        return buffer;
    }

    /**
     * Keep the bottom tangent of the wheel on the belt: a bigger wheel raises the
     * hub, a smaller one lowers it, by radius * (scale - 1). Uses the base radius
     * of the installed tire so different tire sizes are compensated correctly.
     */
    @WrapOperation(method = "renderSafe(Ldev/ryanhcode/offroad/content/blocks/wheel_mount/WheelMountBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE",
                    target = "Ldev/qwxon/tracks/mixin_interface/WheelMountOffsetAccess;tracks$getLerpedHeightOffset(F)D"),
            remap = false)
    private double trackstweaks$fitHeight(WheelMountOffsetAccess access, float partialTick,
                                          Operation<Double> original) {
        double base = original.call(access, partialTick);
        WheelMountBlockEntity be = TRACKSTWEAKS$CURRENT.get();
        if (be == null) {
            return base;
        }
        float scale = ((WheelScaleAccess) be).trackstweaks$getWheelScale();
        if (Math.abs(scale - 1.0f) < 1.0E-4f) {
            return base;
        }
        return base + trackstweaks$wheelRadius(be) * (scale - 1.0f);
    }

    @Unique
    private static double trackstweaks$wheelRadius(WheelMountBlockEntity be) {
        ItemStack held = be.getHeldItem();
        if (held != null && !held.isEmpty()) {
            TireLike tire = held.get(OffroadDataComponents.TIRE);
            if (tire != null) {
                return tire.radius();
            }
        }
        return 0.5;
    }
}
