package dev.feks.trackstweaks;

import java.lang.reflect.Method;
import net.minecraft.resources.ResourceLocation;

// ResourceLocation(String, String) constructor is private in 1.21.1;
// ResourceLocation.fromNamespaceAndPath is the public factory.
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Adds our key to the "Create Simulated" creative tab (Tracks section).
 *
 * The simulated creative tab only shows items registered through
 * {@code SimulatedRegistrate}; third-party items can be added with
 * {@code addExtraItem(ResourceLocation)} on a mod's registrate instance -
 * the Tracks+ instance places them in the "tracks:tracks" section.
 *
 * Done via reflection so we do not hard-depend on the internal API and
 * nothing breaks if the method is renamed in a future Tracks+/Simulated
 * version (the item then still appears in the vanilla tools tab).
 */
final class SimTabIntegration {

    private static final Logger LOGGER = LoggerFactory.getLogger("trackstweaks");

    private SimTabIntegration() {}

    static void registerIntoSimulatedTab(String itemId) {
        try {
            Class<?> tracksClass = Class.forName("dev.qwxon.tracks.Tracks");
            Object registrate = tracksClass.getMethod("getRegistrate").invoke(null);
            Method addExtraItem = findMethod(registrate.getClass(), "addExtraItem");
            if (addExtraItem == null) {
                LOGGER.warn("SimulatedRegistrate.addExtraItem not found - key will not appear in the Create Simulated tab");
                return;
            }
            addExtraItem.setAccessible(true);
            addExtraItem.invoke(registrate, ResourceLocation.fromNamespaceAndPath(TracksTweaks.MODID, itemId));
            LOGGER.info("Added {} to the Create Simulated tab (Tracks section)", itemId);
        } catch (Throwable t) {
            LOGGER.warn("Could not add {} to the Create Simulated tab", itemId, t);
        }
    }

    private static Method findMethod(Class<?> clazz, String name) {
        for (Class<?> c = clazz; c != null; c = c.getSuperclass()) {
            for (Method m : c.getDeclaredMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == 1
                        && m.getParameterTypes()[0] == ResourceLocation.class) {
                    return m;
                }
            }
        }
        return null;
    }
}
