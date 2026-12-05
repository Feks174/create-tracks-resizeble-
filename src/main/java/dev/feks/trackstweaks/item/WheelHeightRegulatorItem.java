package dev.feks.trackstweaks.item;

import dev.feks.trackstweaks.WheelScaleAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * "Roadwheel Height Regulator" - right click an Offroad wheel mount to cycle
 * the visual diameter of the installed roadwheel. Shift-right click cycles
 * backwards. Visual only: hitboxes and physics stay exactly the same.
 */
public class WheelHeightRegulatorItem extends Item {

    /** Visual diameter presets, from smallest to largest. */
    private static final float[] PRESETS = {0.75f, 1.0f, 1.25f};

    public WheelHeightRegulatorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof WheelScaleAccess access)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.PASS;
        }

        float current = access.trackstweaks$getWheelScale();
        int index = nearestIndex(current);
        Player player = context.getPlayer();
        boolean reverse = player != null && player.isShiftKeyDown();
        int next = reverse ? (index + PRESETS.length - 1) % PRESETS.length : (index + 1) % PRESETS.length;

        access.trackstweaks$setWheelScale(PRESETS[next]);
        be.setChanged();

        // Re-send the block entity data so all clients re-render with the new scale.
        BlockState state = level.getBlockState(pos);
        serverLevel.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);

        if (player != null) {
            player.displayClientMessage(Component.translatable("message.trackstweaks.diameter",
                    Math.round(PRESETS[next] * 100.0f)), true);
            player.swing(context.getHand(), true);
        }
        return InteractionResult.SUCCESS_SERVER;
    }

    private static int nearestIndex(float scale) {
        int best = 0;
        float bestDelta = Float.MAX_VALUE;
        for (int i = 0; i < PRESETS.length; i++) {
            float delta = Math.abs(PRESETS[i] - scale);
            if (delta < bestDelta) {
                bestDelta = delta;
                best = i;
            }
        }
        return best;
    }
}
