package dev.feks.trackstweaks;

import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

/**
 * Create: Tracks+ Tweaks
 *
 * Visual-only tweaks for Create: Tracks+ / Offroad wheel mounts:
 *  - "Wide Changer Key" item: changes the visual diameter of the roadwheel
 *    installed in an offroad wheel mount (physics untouched).
 *  - Belt stitching: visually bridges gaps between track belt pieces when
 *    track segments are shifted apart (lateral / longitudinal offsets).
 */
@Mod(TracksTweaks.MODID)
public class TracksTweaks {

    public static final String MODID = "trackstweaks";

    public static final Logger LOGGER = LogUtils.getLogger();

    public TracksTweaks(IEventBus modEventBus) {
        TracksTweaksRegistry.ITEMS.register(modEventBus);
        TracksTweaksRegistry.DATA_COMPONENTS.register(modEventBus);
        modEventBus.addListener(TracksTweaks::addCreative);

        // Tracks+ loads before us (required AFTER dependency), so its
        // registrate already exists here.
        SimTabIntegration.registerIntoSimulatedTab("wide_changer_key");
    }

    private static void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(TracksTweaksRegistry.WIDE_CHANGER_KEY);
        }
    }
}
