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
 * Belt stitching: when neighbouring track segments are shifted apart along
 * the belt travel line (longitudinal offsets), a hairline gap appears at the
 * joints.
 *
 * The belt piece is stretched ONLY along its travel line (the X axis of the
 * render space - longitudinal offsets are added to the x argument), never
 * sideways: the width of the belt stays exactly as the original mod renders
 * it. The stretch wraps the PoseStack and scales around the piece centre, so
 * it is independent of the per-element model axis mapping. Physics and
 * offsets are untouched.
 */
@Mixin(value = SableTrackRenderer.class, remap = false)
public abstract class SableTrackRendererMixin {

    /** Largest gap (in blocks) we are willing to bridge. */
    @Unique
    private static final double TRACKSTWEAKS$MAX_GAP = 0.75;

    /** Deltas below this are considered zero (no visible gap). */
    @Unique
    private static final double TRACKSTWEAKS$MIN_GAP = 0.01;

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

        if (be != null && partialTick != null) {
            float pt = partialTick;
            double selfLong = be.getLerpedLongitudinalOffset(pt);

            Level level = be.getLevel();
            if (level != null) {
                BlockPos pos = be.getBlockPos();
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    BlockEntity neighbour = level.getBlockEntity(pos.relative(dir));
                    if (neighbour instanceof SableTrackBlockEntity other) {
                        double dLong = Math.abs(selfLong - other.getLerpedLongitudinalOffset(pt));
                        if (dLong > lengthGap) {
                            lengthGap = dLong;
                        }
                    }
                }
            }
        }

        lengthGap = TRACKSTWEAKS$clampGap(lengthGap);

        if (lengthGap > 0.0) {
            ms.pushPose();
            // Stretch ONLY along the belt travel line (ms X axis = longitudinal),
            // around the piece centre. Width (Z) is never touched.
            ms.translate(x, y, z);
            ms.scale((float) (1.0 + 2.0 * lengthGap), 1.0f, 1.0f);
            ms.translate(-x, -y, -z);
            original.call(model, state, ms, buffers, light, x, y + TRACKSTWEAKS$ANTI_ZFIGHT, z,
                    slope, widthScale, element, lengthScale, end, scroll, spriteShift);
            ms.popPose();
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
