package github.starfall063.chainmining.util;

import github.starfall063.chainmining.ChainMining;
import github.starfall063.chainmining.ChainMiningConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

public final class ChainMiningHooks {
    private static final Map<Integer, List<BlockPos>> OFFSETS = new HashMap<>();

    private ChainMiningHooks() {
    }

    public static boolean isToolBlacklisted(ItemStack tool) {
        if (tool.isEmpty()) return false;
        String id = BuiltInRegistries.ITEM.getKey(tool.getItem()).toString();
        return matchesAny(ChainMiningConfig.SERVER.toolBlacklist.get(), id);
    }

    public static boolean isBlockBlacklisted(BlockState state) {
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        return matchesAny(ChainMiningConfig.SERVER.blockBlacklist.get(), id);
    }

    public static boolean hasChainMiningAbility(ServerPlayer player, ItemStack tool) {
        if (!ChainMiningConfig.SERVER.requireEnchantment.get() || ChainMiningConfig.SERVER.ignoreHeldItem.get()) return true;
        var enchantment = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(ChainMining.CHAIN_MINING_ENCHANTMENT);
        return EnchantmentHelper.getItemEnchantmentLevel(enchantment, tool) > 0;
    }

    public static boolean canMine(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        if (state.isAir() || !level.hasChunkAt(pos) || state.getDestroyProgress(player, level, pos) <= 0F) return false;
        return player.getAbilities().instabuild || ChainMiningConfig.SERVER.ignoreHeldItem.get() || state.canHarvestBlock(level, pos, player);
    }

    public static List<BlockPos> scan(ServerLevel level, BlockPos origin, BlockIdentity source, BlockMatchMode matchMode,
                                      int maxBlocks, int neighborRange, ServerPlayer player, ChainShapeMode shape, Direction hitFace) {
        return switch (shape) {
            case PLANE -> scanLine(level, origin, source, matchMode, maxBlocks, neighborRange, player, hitFace);
            case TUNNEL -> scanTunnel(level, origin, source, matchMode, maxBlocks, neighborRange, player, hitFace);
            case SHAPELESS -> scanShapeless(level, origin, source, matchMode, maxBlocks, neighborRange, player);
        };
    }

    private static List<BlockPos> scanLine(ServerLevel level, BlockPos origin, BlockIdentity source, BlockMatchMode mode,
                                           int max, int range, ServerPlayer player, Direction face) {
        List<BlockPos> result = new ArrayList<>();
        result.add(origin.immutable());
        if (face == null) return result;
        Direction direction = face.getOpposite();
        int gaps = 0;
        for (int depth = 1; result.size() < max && depth <= max + range; depth++) {
            BlockPos pos = origin.relative(direction, depth);
            if (matches(level, pos, source, mode, player)) {
                gaps = 0;
                result.add(pos.immutable());
            } else if (++gaps > range) {
                break;
            }
        }
        return result;
    }

    private static List<BlockPos> scanTunnel(ServerLevel level, BlockPos origin, BlockIdentity source, BlockMatchMode mode,
                                             int max, int range, ServerPlayer player, Direction face) {
        List<BlockPos> result = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        result.add(origin.immutable());
        visited.add(origin.immutable());
        if (face == null) return result;
        Direction direction = face.getOpposite();
        int gaps = 0;
        for (int depth = 0; result.size() < max && depth <= max + range; depth++) {
            BlockPos center = origin.relative(direction, depth);
            boolean layerMatched = false;
            for (int a = -1; a <= 1 && result.size() < max; a++) {
                for (int b = -1; b <= 1 && result.size() < max; b++) {
                    BlockPos pos = switch (direction.getAxis()) {
                        case X -> center.offset(0, a, b);
                        case Y -> center.offset(a, 0, b);
                        case Z -> center.offset(a, b, 0);
                    };
                    if (!visited.add(pos.immutable()) || !matches(level, pos, source, mode, player)) continue;
                    result.add(pos.immutable());
                    layerMatched = true;
                }
            }
            if (depth > 0 && !layerMatched && ++gaps > range) break;
            if (layerMatched) gaps = 0;
        }
        return result;
    }

    private static List<BlockPos> scanShapeless(ServerLevel level, BlockPos origin, BlockIdentity source, BlockMatchMode mode,
                                                int max, int range, ServerPlayer player) {
        List<BlockPos> result = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        BlockPos start = origin.immutable();
        result.add(start);
        visited.add(start);
        queue.add(start);
        List<BlockPos> offsets = OFFSETS.computeIfAbsent(range, ChainMiningHooks::createOffsets);
        int visitLimit = Math.max(max * offsets.size(), max);
        while (!queue.isEmpty() && result.size() < max && visited.size() <= visitLimit) {
            BlockPos current = queue.remove();
            for (BlockPos offset : offsets) {
                BlockPos pos = current.offset(offset);
                if (!visited.add(pos.immutable()) || !matches(level, pos, source, mode, player)) continue;
                BlockPos immutable = pos.immutable();
                result.add(immutable);
                queue.add(immutable);
                if (result.size() >= max) break;
            }
        }
        return result;
    }

    private static boolean matches(ServerLevel level, BlockPos pos, BlockIdentity source, BlockMatchMode mode, ServerPlayer player) {
        if (!level.hasChunkAt(pos)) return false;
        BlockState state = level.getBlockState(pos);
        return !isBlockBlacklisted(state) && canMine(level, pos, state, player) && source.matches(level, pos, state, mode);
    }

    private static List<BlockPos> createOffsets(int range) {
        List<BlockPos> offsets = new ArrayList<>();
        for (int x = -range; x <= range; x++) {
            for (int y = -range; y <= range; y++) {
                for (int z = -range; z <= range; z++) {
                    if (x != 0 || y != 0 || z != 0) offsets.add(new BlockPos(x, y, z));
                }
            }
        }
        offsets.sort(Comparator.comparingDouble(pos -> pos.distSqr(BlockPos.ZERO)));
        return List.copyOf(offsets);
    }

    private static boolean matchesAny(List<? extends String> patterns, String value) {
        for (String pattern : patterns) {
            String trimmed = pattern.trim();
            if (!trimmed.isEmpty() && WildcardMatcher.matches(trimmed, value)) return true;
        }
        return false;
    }
}
