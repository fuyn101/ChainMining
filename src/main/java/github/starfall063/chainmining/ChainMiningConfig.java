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
            shape = builder.define("shape", "shapeless");
            matchMode = builder.define("matchMode", "meta");
            hudPosition = builder.define("hudPosition", "top_left");
            previewColor = builder.define("previewColor", "FFE65CEB");
            previewRenderLimit = builder.defineInRange("previewRenderLimit", 128, 1, 1024);
            neighborRange = builder.defineInRange("neighborRange", 1, 1, 5);
            enablePreview = builder.define("enablePreview", true);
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
            requireEnchantment = builder.define("requireEnchantment", false);
            maxBlocks = builder.defineInRange("maxBlocks", 128, 1, 1024);
            exhaustionPerBlock = builder.defineInRange("exhaustionPerBlock", 0.1D, 0D, 20D);
            minFoodLevel = builder.defineInRange("minFoodLevel", 1, 0, 20);
            ignoreHeldItem = builder.define("ignoreHeldItem", false);
            toolBlacklist = builder.defineListAllowEmpty("toolBlacklist", List.of(), ChainMiningConfig::isString);
            blockBlacklist = builder.defineListAllowEmpty("blockBlacklist", List.of(), ChainMiningConfig::isString);
            nbtMatchKeys = builder.defineListAllowEmpty("nbtMatchKeys", List.of("id", "tier", "type"), ChainMiningConfig::isString);
            builder.pop();
        }
    }

    private static boolean isString(Object value) {
        return value instanceof String;
    }
}
