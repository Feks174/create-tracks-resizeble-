package dev.feks.trackstweaks;

import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

/**
 * Create: Tracks+ Tweaks
 *
 * Visual-only tweaks for Create: Tracks+ / Offroad wheel mounts:
 *  - "Roadwheel Height Regulator" item: changes the visual diameter of the
 *    roadwheel installed in an offroad wheel mount (physics untouched).
 *  - Belt stitching: visually bridges gaps between track belt pieces when
 *    track segments are shifted apart (lateral / longitudinal offsets).
 */
@Mod(TracksTweaks.MODID)
public class TracksTweaks {

    public static final String MODID = "trackstweaks";

    public TracksTweaks(IEventBus modEventBus) {
        TracksTweaksRegistry.ITEMS.register(modEventBus);
        modEventBus.addListener(TracksTweaks::addCreative);
    }

    private static void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(TracksTweaksRegistry.WHEEL_HEIGHT_REGULATOR);
        }
    }
}
