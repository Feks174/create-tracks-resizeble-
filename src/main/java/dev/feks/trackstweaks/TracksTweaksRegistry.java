package dev.feks.trackstweaks;

import dev.feks.trackstweaks.item.WideChangerKeyItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TracksTweaksRegistry {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TracksTweaks.MODID);

    public static final DeferredItem<WideChangerKeyItem> WIDE_CHANGER_KEY =
            ITEMS.registerItem("wide_changer_key", WideChangerKeyItem::new,
                    new Item.Properties().stacksTo(1));

    private TracksTweaksRegistry() {}
}
