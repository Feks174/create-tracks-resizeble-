package dev.feks.trackstweaks.mixin;

import dev.feks.trackstweaks.TracksTweaks;
import dev.feks.trackstweaks.item.WideChangerKeyItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import dev.ryanhcode.offroad.content.blocks.wheel_mount.WheelMountBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Offroad's WheelMountBlock.useItemOn consumes EVERY click on the mount
 * (empty hand / wrong item = swap the roadwheel into the inventory), so an
 * item's useOn never runs while pointing at a mount. We intercept the click
 * at the HEAD of the block method when the player holds the Wide Changer
 * Key and route it to the key's logic instead.
 */
@Mixin(value = WheelMountBlock.class, remap = false)
public abstract class WheelMountBlockMixin {

    @Inject(method = "useItemOn(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/ItemInteractionResult;",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void trackstweaks$interceptKey(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                           Player player, InteractionHand hand, BlockHitResult hit,
                                           CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (stack.getItem() instanceof WideChangerKeyItem) {
            BlockEntity be = level.getBlockEntity(pos);
            TracksTweaks.LOGGER.info("[Trackstweaks] key click intercepted at {} ({}), be={}",
                    pos, level.isClientSide() ? "client" : "server",
                    be == null ? "null" : be.getClass().getName());
            cir.setReturnValue(WideChangerKeyItem.useOnMount(stack, level, pos, player, hand));
        }
    }
}
