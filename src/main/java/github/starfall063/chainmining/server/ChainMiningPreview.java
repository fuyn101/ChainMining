package github.starfall063.chainmining.server;

import github.starfall063.chainmining.ChainMiningConfig;
import github.starfall063.chainmining.network.ChainMiningNetwork;
import github.starfall063.chainmining.util.BlockIdentity;
import github.starfall063.chainmining.util.ChainMiningHooks;
import github.starfall063.chainmining.util.ChainMiningStateManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public final class ChainMiningPreview {
    private ChainMiningPreview() {
    }

    public static void recompute(ServerPlayer player) {
        ChainMiningStateManager.PlayerState state = ChainMiningStateManager.serverState(player.getUUID());
        if (!state.enabled || state.target == null || player.blockPosition().distSqr(state.target) > 64D) {
            ChainMiningNetwork.sendPreview(player, 0, List.of());
            return;
        }
        ServerLevel level = player.serverLevel();
        BlockPos target = state.target;
        if (!level.hasChunkAt(target)) {
            ChainMiningNetwork.sendPreview(player, 0, List.of());
            return;
        }
        BlockState blockState = level.getBlockState(target);
        ItemStack tool = player.getMainHandItem();
        if ((!player.getAbilities().instabuild && (ChainMiningHooks.isToolBlacklisted(tool)
                || ChainMiningHooks.isBlockBlacklisted(blockState)
                || !ChainMiningHooks.canMine(level, target, blockState, player)
                || !ChainMiningHooks.hasChainMiningAbility(player, tool))) || blockState.isAir()) {
            ChainMiningNetwork.sendPreview(player, 0, List.of());
            return;
        }
        BlockIdentity identity = BlockIdentity.from(level, target, blockState, state.matchMode);
        List<BlockPos> blocks = ChainMiningHooks.scan(level, target, identity, state.matchMode,
                ChainMiningConfig.SERVER.maxBlocks.get(), state.neighborRange, player, state.shape, state.hitFace);
        ChainMiningNetwork.sendPreview(player, blocks.size(), blocks.subList(0, Math.min(blocks.size(), 1024)));
    }
}
