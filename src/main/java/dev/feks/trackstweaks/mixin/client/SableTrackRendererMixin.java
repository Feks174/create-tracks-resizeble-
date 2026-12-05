package dev.feks.trackstweaks.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.feks.trackstweaks.TracksTweaks;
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
 * In the renderer space of {@code renderBeltPartial} the X axis IS the belt
 * travel line (the longitudinal offset is passed as the x argument, the
 * lateral offset as z - verified against Tracks+ bytecode). So the belt piece
 * is stretched ONLY along X, never sideways: the belt width stays exactly as
 * the original mod renders it.
 *
 * Gap source: the difference between this segment's longitudinal offset and
 * its neighbours'. If no track-block neighbours can be resolved (e.g. on
 * contraptions), the segment's own longitudinal offset is used as a fallback,
 * since the gap to the un-shifted neighbour equals the offset itself.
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

    @Unique
    private static int TRACKSTWEAKS$LOG_COUNT = 0;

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
                int trackNeighbours = 0;
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    BlockEntity neighbour = level.getBlockEntity(pos.relative(dir));
                    if (neighbour instanceof SableTrackBlockEntity other) {
                        trackNeighbours++;
                        double dLong = Math.abs(selfLong - other.getLerpedLongitudinalOffset(pt));
                        if (dLong > lengthGap) {
                            lengthGap = dLong;
                        }
                    }
                }
                if (trackNeighbours == 0) {
                    // No track neighbours resolvable: fall back to the segment's
                    // own longitudinal offset - the gap to the un-shifted
                    // neighbour equals the offset itself.
                    lengthGap = Math.abs(selfLong);
                }
                if (TRACKSTWEAKS$LOG_COUNT < 12) {
                    TRACKSTWEAKS$LOG_COUNT++;
                    double selfLat = be.getLerpedLateralOffset(pt);
                    TracksTweaks.LOGGER.info(
                            "[Trackstweaks] stitch: pos={} selfLong={} selfLat={} neighbours={} gap={}",
                            pos, String.format("%.3f", selfLong), String.format("%.3f", selfLat),
                            trackNeighbours, String.format("%.3f", lengthGap));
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
