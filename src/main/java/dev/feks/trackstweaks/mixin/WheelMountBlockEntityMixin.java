package dev.feks.trackstweaks.mixin;

import dev.feks.trackstweaks.WheelScaleAccess;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import dev.ryanhcode.offroad.content.blocks.wheel_mount.WheelMountBlockEntity;

/**
 * Stores the visual wheel diameter scale and the "invisible plug" flag on
 * Offroad's wheel mount block entity. Injected at the tail of the Create-style
 * write/read methods, which are used both for disk saves and for client sync
 * (getUpdateTag), so both values are persisted and synced without custom
 * packets.
 */
@Mixin(value = WheelMountBlockEntity.class, remap = false)
public abstract class WheelMountBlockEntityMixin implements WheelScaleAccess {

    @Unique
    private static final String TRACKSTWEAKS_SCALE_KEY = "TrackstweaksWheelScale";

    @Unique
    private static boolean TRACKSTWEAKS$LOGGED_ATTACH = false;

    @Unique
    private static final String TRACKSTWEAKS_HIDDEN_KEY = "TrackstweaksWheelHidden";

    @Unique
    private float trackstweaks$wheelScale = 1.0f;

    @Unique
    private boolean trackstweaks$wheelHidden = false;

    @Inject(method = "write(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;Z)V",
            at = @At("TAIL"), remap = false)
    private void trackstweaks$write(CompoundTag tag, HolderLookup.Provider provider, boolean clientPacket,
                                    CallbackInfo ci) {
        if (!TRACKSTWEAKS$LOGGED_ATTACH) {
            TRACKSTWEAKS$LOGGED_ATTACH = true;
            dev.feks.trackstweaks.TracksTweaks.LOGGER.info("[Trackstweaks] wheel mount BE mixin active");
        }
        if (Math.abs(trackstweaks$wheelScale - 1.0f) > 1.0E-4f) {
            tag.putFloat(TRACKSTWEAKS_SCALE_KEY, trackstweaks$wheelScale);
        }
        if (trackstweaks$wheelHidden) {
            tag.putBoolean(TRACKSTWEAKS_HIDDEN_KEY, true);
        }
    }

    @Inject(method = "read(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;Z)V",
            at = @At("TAIL"), remap = false)
    private void trackstweaks$read(CompoundTag tag, HolderLookup.Provider provider, boolean clientPacket,
                                   CallbackInfo ci) {
        trackstweaks$wheelScale = tag.contains(TRACKSTWEAKS_SCALE_KEY) ? tag.getFloat(TRACKSTWEAKS_SCALE_KEY) : 1.0f;
        if (trackstweaks$wheelScale <= 0.0f || !Float.isFinite(trackstweaks$wheelScale)) {
            trackstweaks$wheelScale = 1.0f;
        }
        trackstweaks$wheelHidden = tag.getBoolean(TRACKSTWEAKS_HIDDEN_KEY);
    }

    @Override
    public float trackstweaks$getWheelScale() {
        return trackstweaks$wheelScale;
    }

    @Override
    public void trackstweaks$setWheelScale(float scale) {
        trackstweaks$wheelScale = Mth.clamp(scale, 0.25f, 4.0f);
    }

    @Override
    public boolean trackstweaks$isWheelHidden() {
        return trackstweaks$wheelHidden;
    }

    @Override
    public void trackstweaks$setWheelHidden(boolean hidden) {
        trackstweaks$wheelHidden = hidden;
    }
}
