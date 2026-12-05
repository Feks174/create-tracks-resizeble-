package dev.feks.trackstweaks;

/**
 * Duck interface injected into Offroad's {@code WheelMountBlockEntity}
 * by {@link dev.feks.trackstweaks.mixin.WheelMountBlockEntityMixin}.
 *
 * Holds the VISUAL wheel diameter scale and the "invisible plug" flag.
 * Physics / hitboxes / collision are never touched - the values are only
 * read by the client renderer.
 */
public interface WheelScaleAccess {

    /** 1.0 = original diameter. */
    float trackstweaks$getWheelScale();

    /** Clamped to a sane range; persisted in the block entity NBT. */
    void trackstweaks$setWheelScale(float scale);

    /** true = the roadwheel is rendered invisible (belt plug mode). */
    boolean trackstweaks$isWheelHidden();

    /** Persisted in the block entity NBT. */
    void trackstweaks$setWheelHidden(boolean hidden);
}
