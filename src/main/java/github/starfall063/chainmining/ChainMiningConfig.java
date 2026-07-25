package github.starfall063.chainmining;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

public final class ChainMiningConfig {
    public static final ModConfigSpec CLIENT_SPEC;
    public static final ModConfigSpec SERVER_SPEC;
    public static final Client CLIENT;
    public static final Server SERVER;

    static {
        ModConfigSpec.Builder clientBuilder = new ModConfigSpec.Builder();
        CLIENT = new Client(clientBuilder);
        CLIENT_SPEC = clientBuilder.build();

        ModConfigSpec.Builder serverBuilder = new ModConfigSpec.Builder();
        SERVER = new Server(serverBuilder);
        SERVER_SPEC = serverBuilder.build();
    }

    private ChainMiningConfig() {
    }

    public static final class Client {
        public final ModConfigSpec.ConfigValue<String> shape;
        public final ModConfigSpec.ConfigValue<String> matchMode;
        public final ModConfigSpec.ConfigValue<String> hudPosition;
        public final ModConfigSpec.ConfigValue<String> previewColor;
        public final ModConfigSpec.IntValue previewRenderLimit;
        public final ModConfigSpec.IntValue neighborRange;
        public final ModConfigSpec.BooleanValue enablePreview;

        private Client(ModConfigSpec.Builder builder) {
            builder.push("client");
            shape = builder.comment("Chain shape: shapeless, plane, or tunnel.")
                    .translation("config.chainmining.shape")
                    .defineInList("shape", "shapeless", List.of("shapeless", "plane", "tunnel"));
            matchMode = builder.comment("Block match mode: meta, nbt, nbt_meta, or registry.")
                    .translation("config.chainmining.match_mode")
                    .defineInList("matchMode", "meta", List.of("meta", "nbt", "nbt_meta", "registry"));
            hudPosition = builder.comment("HUD position: top_left or top_right.")
                    .translation("config.chainmining.hud_position")
                    .defineInList("hudPosition", "top_left", List.of("top_left", "top_right"));
            previewColor = builder.comment("Preview color as ARGB hex, or rainbow.")
                    .translation("config.chainmining.preview_color")
                    .define("previewColor", "FFE65CEB");
            previewRenderLimit = builder.comment("Maximum preview boxes rendered on the client.")
                    .translation("config.chainmining.preview_render_limit")
                    .defineInRange("previewRenderLimit", 128, 1, 1024);
            neighborRange = builder.comment("Neighbor search radius used by shapeless mining.")
                    .translation("config.chainmining.neighbor_range")
                    .defineInRange("neighborRange", 1, 1, 5);
            enablePreview = builder.comment("Render the chain mining preview.")
                    .translation("config.chainmining.enable_preview")
                    .define("enablePreview", true);
            builder.pop();
        }
    }

    public static final class Server {
        public final ModConfigSpec.BooleanValue requireEnchantment;
        public final ModConfigSpec.IntValue maxBlocks;
        public final ModConfigSpec.DoubleValue exhaustionPerBlock;
        public final ModConfigSpec.IntValue minFoodLevel;
        public final ModConfigSpec.BooleanValue ignoreHeldItem;
        public final ModConfigSpec.ConfigValue<List<? extends String>> toolBlacklist;
        public final ModConfigSpec.ConfigValue<List<? extends String>> blockBlacklist;
        public final ModConfigSpec.ConfigValue<List<? extends String>> nbtMatchKeys;

        private Server(ModConfigSpec.Builder builder) {
            builder.push("server");
            requireEnchantment = builder.comment("Require the Chain Mining enchantment on the held tool.")
                    .translation("config.chainmining.require_enchantment")
                    .define("requireEnchantment", false);
            maxBlocks = builder.comment("Maximum blocks broken by one chain operation.")
                    .translation("config.chainmining.max_blocks")
                    .defineInRange("maxBlocks", 128, 1, 1024);
            exhaustionPerBlock = builder.comment("Exhaustion added for every successfully broken block.")
                    .translation("config.chainmining.exhaustion_per_block")
                    .defineInRange("exhaustionPerBlock", 0.1D, 0D, 20D);
            minFoodLevel = builder.comment("Minimum food level required to start and continue chain mining.")
                    .translation("config.chainmining.min_food_level")
                    .defineInRange("minFoodLevel", 1, 0, 20);
            ignoreHeldItem = builder.comment("Allow chain mining without checking whether the held item can harvest the block.")
                    .translation("config.chainmining.ignore_held_item")
                    .define("ignoreHeldItem", false);
            toolBlacklist = builder.comment("Tool registry IDs that cannot trigger chain mining. Wildcards are supported.")
                    .translation("config.chainmining.tool_blacklist")
                    .defineListAllowEmpty("toolBlacklist", List.of(), () -> "minecraft:wooden_pickaxe", ChainMiningConfig::isString);
            blockBlacklist = builder.comment("Block registry IDs excluded from chain mining. Wildcards are supported.")
                    .translation("config.chainmining.block_blacklist")
                    .defineListAllowEmpty("blockBlacklist", List.of(), () -> "minecraft:obsidian", ChainMiningConfig::isString);
            nbtMatchKeys = builder.comment("Block entity data paths compared by NBT match modes.")
                    .translation("config.chainmining.nbt_match_keys")
                    .defineListAllowEmpty("nbtMatchKeys", List.of("id", "tier", "type"), () -> "id", ChainMiningConfig::isString);
            builder.pop();
        }
    }

    private static boolean isString(Object value) {
        return value instanceof String;
    }
}
