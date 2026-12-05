package dev.feks.trackstweaks;

import dev.feks.trackstweaks.item.WheelHeightRegulatorItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TracksTweaksRegistry {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TracksTweaks.MODID);

    public static final DeferredItem<WheelHeightRegulatorItem> WHEEL_HEIGHT_REGULATOR =
            ITEMS.registerItem("wheel_height_regulator", WheelHeightRegulatorItem::new,
                    new Item.Properties().stacksTo(1));

    private TracksTweaksRegistry() {}
}
