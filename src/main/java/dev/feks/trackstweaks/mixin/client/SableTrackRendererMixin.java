package dev.feks.trackstweaks.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.qwxon.tracks.client.TrackRenderTuning;
import dev.qwxon.tracks.content.blocks.sable_track.SableTrackBlockEntity;
import dev.qwxon.tracks.content.blocks.sable_track.SableTrackRenderer;
import net.createmod.catnip.render.SpriteShiftEntry;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/**
 * Belt stitching: when neighbouring track segments are shifted apart
 * (lateral / longitudinal offsets), the belt pieces visually separate and a
 * gap appears. This stretches each belt piece along its length (and slightly
 * in width) by the largest offset difference to its horizontal neighbours, so
 * neighbouring pieces overlap and the belt looks continuous again.
 *
 * It only touches the visuals of the belt render - physics and offsets are
 * untouched.
 */
@Mixin(value = SableTrackRenderer.class, remap = false)
public abstract class SableTrackRendererMixin {

    /** Largest gap (in blocks) we are willing to bridge. */
    @Unique
    private static final double TRACKSTWEAKS$MAX_GAP = 0.75;

    /** Deltas below this are considered zero (no visible gap). */
    @Unique
    private static final double TRACKSTWEAKS$MIN_GAP = 0.02;

    /** Tiny vertical offset applied to stretched pieces to avoid z-fighting. */
    @Unique
    private static final double TRACKSTWEAKS$ANTI_ZFIGHT = 0.0015;

    @Unique
    private static final ThreadLocal<SableTrackBlockEntity> TRACKSTWEAKS$BE = new ThreadLocal<>();

    @Unique
    private static final ThreadLocal<Float> TRACKSTWEAKS$PARTIAL_TICK = new ThreadLocal<>();

    @Inject(method = "renderSafe(Ldev/qwxon/tracks/content/blocks/sable_track/SableTrackBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"), remap = false)
    private void trackstweaks$capture(SableTrackBlockEntity be, float partialTick, PoseStack ms,
                                      MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        TRACKSTWEAKS$BE.set(be);
        TRACKSTWEAKS$PARTIAL_TICK.set(partialTick);
    }

    @Inject(method = "renderSafe(Ldev/qwxon/tracks/content/blocks/sable_track/SableTrackBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("RETURN"), remap = false)
    private void trackstweaks$clear(CallbackInfo ci) {
        TRACKSTWEAKS$BE.remove();
        TRACKSTWEAKS$PARTIAL_TICK.remove();
    }

    /**
     * Wraps all renderBeltPartial calls (top / bottom / wrapped belt). The last
     * float argument scales the piece along the belt length, the second-to-last
     * float scales its width. We stretch both based on the offset deltas to the
     * horizontal neighbours and nudge the piece up a hair to prevent z-fighting
     * where pieces now overlap.
     */
    @WrapOperation(method = "renderSafe(Ldev/qwxon/tracks/content/blocks/sable_track/SableTrackBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE",
                    target = "Ldev/qwxon/tracks/content/blocks/sable_track/SableTrackRenderer;renderBeltPartial(Ldev/engine_room/flywheel/lib/model/baked/PartialModel;Lnet/minecraft/world/level/block/state/BlockState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IDDDFFLdev/qwxon/tracks/client/TrackRenderTuning$Element;FZFLnet/createmod/catnip/render/SpriteShiftEntry;)V"),
            remap = false)
    private void trackstweaks$stitchBelt(PartialModel model, BlockState state, PoseStack ms,
                                         MultiBufferSource buffers, int light,
                                         double x, double y, double z,
                                         float slope, float widthScale, TrackRenderTuning.Element element,
                                         float lengthScale, boolean end, float scroll, SpriteShiftEntry spriteShift,
                                         Operation<Void> original) {
        SableTrackBlockEntity be = TRACKSTWEAKS$BE.get();
        Float partialTick = TRACKSTWEAKS$PARTIAL_TICK.get();

        double lengthGap = 0.0;
        double widthGap = 0.0;

        if (be != null && partialTick != null) {
            float pt = partialTick;
            double selfLong = be.getLerpedLongitudinalOffset(pt);
            double selfLat = be.getLerpedLateralOffset(pt);

            Level level = be.getLevel();
            if (level != null) {
                BlockPos pos = be.getBlockPos();
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    BlockEntity neighbour = level.getBlockEntity(pos.relative(dir));
                    if (neighbour instanceof SableTrackBlockEntity other) {
                        double dLong = Math.abs(selfLong - other.getLerpedLongitudinalOffset(pt));
                        double dLat = Math.abs(selfLat - other.getLerpedLateralOffset(pt));
                        if (dLong > lengthGap) {
                            lengthGap = dLong;
                        }
                        if (dLat > widthGap) {
                            widthGap = dLat;
                        }
                    }
                }
            }
        }

        lengthGap = TRACKSTWEAKS$clampGap(lengthGap);
        widthGap = TRACKSTWEAKS$clampGap(widthGap);

        if (lengthGap > 0.0 || widthGap > 0.0) {
            float newLengthScale = lengthScale * (float) (1.0 + 2.0 * lengthGap);
            float newWidthScale = widthScale * (float) (1.0 + 2.0 * widthGap);
            double newY = y + TRACKSTWEAKS$ANTI_ZFIGHT;
            original.call(model, state, ms, buffers, light, x, newY, z,
                    slope, newWidthScale, element, newLengthScale, end, scroll, spriteShift);
            return;
        }

        original.call(model, state, ms, buffers, light, x, y, z,
                slope, widthScale, element, lengthScale, end, scroll, spriteShift);
    }

    @Unique
    private static double TRACKSTWEAKS$clampGap(double gap) {
        if (!Double.isFinite(gap) || gap < TRACKSTWEAKS$MIN_GAP) {
            return 0.0;
        }
        return Math.min(gap, TRACKSTWEAKS$MAX_GAP);
    }
}
