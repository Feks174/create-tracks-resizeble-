package dev.feks.trackstweaks.item;

import dev.feks.trackstweaks.TracksTweaks;
import dev.feks.trackstweaks.TracksTweaksRegistry;
import dev.feks.trackstweaks.WheelScaleAccess;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * "Wide Changer Key" - two modes, switched by right-clicking in the air:
 *
 *  - DIAMETER mode: right-click a wheel mount to cycle the VISUAL diameter of
 *    the installed roadwheel (Shift-right-click cycles backwards).
 *  - PLUG mode: right-click a wheel mount to hide / show the roadwheel. An
 *    invisible roadwheel works as a "plug" - the track belt still renders
 *    around the mount, so it extends the belt across gaps.
 *
 * Visual only: hitboxes and physics stay exactly the same.
 */
public class WideChangerKeyItem extends Item {

    /** Visual diameter presets, from smallest to largest. */
    public static final float[] PRESETS = {0.75f, 1.0f, 1.25f};

    public static final int MODE_DIAMETER = 0;
    public static final int MODE_PLUG = 1;

    public WideChangerKeyItem(Properties properties) {
        super(properties);
    }

    /** Right-click in the air: switch the key mode (like the original suspension key). */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            int mode = (getMode(stack) + 1) % 2;
            setMode(stack, mode);
            player.displayClientMessage(Component.translatable(mode == MODE_PLUG
                    ? "message.trackstweaks.mode_plug"
                    : "message.trackstweaks.mode_diameter"), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /**
     * Called from {@code WheelMountBlockMixin} at the HEAD of Offroad's
     * {@code WheelMountBlock.useItemOn}, because that block method consumes
     * every click (it swaps the roadwheel) and the item's useOn never runs.
     */
    public static ItemInteractionResult useOnMount(ItemStack stack, Level level, BlockPos pos,
                                                   Player player, InteractionHand hand) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof WheelScaleAccess access)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide()) {
            return ItemInteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (getMode(stack) == MODE_PLUG) {
            boolean hidden = !access.trackstweaks$isWheelHidden();
            access.trackstweaks$setWheelHidden(hidden);
            player.displayClientMessage(Component.translatable(hidden
                    ? "message.trackstweaks.plug_on"
                    : "message.trackstweaks.plug_off"), true);
        } else {
            int index = nearestIndex(access.trackstweaks$getWheelScale());
            int next = player.isShiftKeyDown()
                    ? (index + PRESETS.length - 1) % PRESETS.length
                    : (index + 1) % PRESETS.length;
            access.trackstweaks$setWheelScale(PRESETS[next]);
            player.displayClientMessage(Component.translatable("message.trackstweaks.diameter",
                    Math.round(PRESETS[next] * 100.0f)), true);
        }

        be.setChanged();
        BlockState state = level.getBlockState(pos);
        serverLevel.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        player.swing(hand, true);
        return ItemInteractionResult.sidedSuccess(false);
    }

    public static int getMode(ItemStack stack) {
        Integer mode = stack.get(TracksTweaksRegistry.KEY_MODE.get());
        return mode == null ? MODE_DIAMETER : mode;
    }

    public static void setMode(ItemStack stack, int mode) {
        stack.set(TracksTweaksRegistry.KEY_MODE.get(), mode);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.trackstweaks.wide_changer_key.summary")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.trackstweaks.wide_changer_key.mode")
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.trackstweaks.wide_changer_key.diameter")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.trackstweaks.wide_changer_key.plug")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.trackstweaks.wide_changer_key.visual")
                .withStyle(ChatFormatting.DARK_GRAY));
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
