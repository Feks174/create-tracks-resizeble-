package dev.feks.trackstweaks;

import com.mojang.serialization.Codec;
import dev.feks.trackstweaks.item.WideChangerKeyItem;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TracksTweaksRegistry {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TracksTweaks.MODID);
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(TracksTweaks.MODID);

    public static final DeferredItem<WideChangerKeyItem> WIDE_CHANGER_KEY =
            ITEMS.registerItem("wide_changer_key", WideChangerKeyItem::new,
                    new Item.Properties().stacksTo(1));

    /** Selected mode of the Wide Changer Key: 0 = diameter, 1 = plug. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> KEY_MODE =
            DATA_COMPONENTS.registerComponentType("key_mode",
                    builder -> builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    private TracksTweaksRegistry() {}
}
