package github.starfall063.chainmining.server;

import github.starfall063.chainmining.ChainMining;
import github.starfall063.chainmining.ChainMiningConfig;
import github.starfall063.chainmining.util.BlockIdentity;
import github.starfall063.chainmining.util.ChainMiningHooks;
import github.starfall063.chainmining.util.ChainMiningStateManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = ChainMining.MOD_ID)
public final class ChainMiningEvents {
    private static final Map<UUID, ChainSession> SESSIONS = new ConcurrentHashMap<>();

    private ChainMiningEvents() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || !(event.getLevel() instanceof ServerLevel level)) return;
        UUID id = player.getUUID();
        if (SESSIONS.containsKey(id) || !ChainMiningStateManager.isServerEnabled(id)) return;

        ChainMiningStateManager.PlayerState playerState = ChainMiningStateManager.serverState(id);
        BlockPos origin = event.getPos();
        BlockState originState = event.getState();
        ItemStack tool = player.getMainHandItem();
        if (!player.getAbilities().instabuild) {
            if (ChainMiningHooks.isToolBlacklisted(tool) || ChainMiningHooks.isBlockBlacklisted(originState)
                    || !ChainMiningHooks.canMine(level, origin, originState, player)
                    || !ChainMiningHooks.hasChainMiningAbility(player, tool)
                    || player.getFoodData().getFoodLevel() < ChainMiningConfig.SERVER.minFoodLevel.get()) return;
        }

        BlockIdentity identity = BlockIdentity.from(level, origin, originState, playerState.matchMode);
        List<BlockPos> blocks = ChainMiningHooks.scan(level, origin, identity, playerState.matchMode,
                ChainMiningConfig.SERVER.maxBlocks.get(), playerState.neighborRange, player, playerState.shape, playerState.hitFace);
        if (blocks.size() <= 1) return;

        event.setCanceled(true);
        ChainSession session = new ChainSession(Set.copyOf(blocks), player.position());
        SESSIONS.put(id, session);
        try {
            for (BlockPos pos : blocks) {
                if (!player.getAbilities().instabuild && player.getFoodData().getFoodLevel() < ChainMiningConfig.SERVER.minFoodLevel.get()) break;
                BlockState state = level.getBlockState(pos);
                ItemStack currentTool = player.getMainHandItem();
                if (!player.getAbilities().instabuild && (ChainMiningHooks.isToolBlacklisted(currentTool)
                        || ChainMiningHooks.isBlockBlacklisted(state)
                        || !ChainMiningHooks.hasChainMiningAbility(player, currentTool)
                        || !ChainMiningHooks.canMine(level, pos, state, player))) break;
                if (!level.hasChunkAt(pos) || !player.gameMode.destroyBlock(pos)) continue;
                if (!player.getAbilities().instabuild) player.causeFoodExhaustion(ChainMiningConfig.SERVER.exhaustionPerBlock.get().floatValue());
            }
        } finally {
            SESSIONS.remove(id);
            flushSession(level, session);
            ChainMiningPreview.recompute(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlockDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player)) return;
        ChainSession session = SESSIONS.get(player.getUUID());
        if (session == null || !session.positions.contains(event.getPos())) return;

        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (!stack.isEmpty()) session.drops.add(stack.copy());
        }
        event.getDrops().clear();
        session.experience += event.getDroppedExperience();
        event.setDroppedExperience(0);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ChainMiningStateManager.clearServerState(event.getEntity().getUUID());
        SESSIONS.remove(event.getEntity().getUUID());
    }

    private static void flushSession(ServerLevel level, ChainSession session) {
        List<ItemStack> merged = new ArrayList<>();
        for (ItemStack drop : session.drops) {
            int remaining = drop.getCount();
            for (ItemStack existing : merged) {
                if (remaining <= 0) break;
                if (!ItemStack.isSameItemSameComponents(existing, drop)) continue;
                int moved = Math.min(remaining, existing.getMaxStackSize() - existing.getCount());
                existing.grow(moved);
                remaining -= moved;
            }
            while (remaining > 0) {
                ItemStack stack = drop.copy();
                int count = Math.min(remaining, stack.getMaxStackSize());
                stack.setCount(count);
                merged.add(stack);
                remaining -= count;
            }
        }

        for (ItemStack stack : merged) {
            ItemEntity entity = new ItemEntity(level, session.feet.x, session.feet.y + 0.15D, session.feet.z, stack);
            entity.setDefaultPickUpDelay();
            entity.setDeltaMovement(0D, 0.1D, 0D);
            level.addFreshEntity(entity);
        }
        if (session.experience > 0) {
            ExperienceOrb.award(level, session.feet.add(0D, 0.25D, 0D), session.experience);
        }
    }

    private static final class ChainSession {
        private final Set<BlockPos> positions;
        private final Vec3 feet;
        private final List<ItemStack> drops = new ArrayList<>();
        private int experience;

        private ChainSession(Set<BlockPos> positions, Vec3 feet) {
            this.positions = positions;
            this.feet = feet;
        }
    }
}
