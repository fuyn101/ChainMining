package github.starfall063.chainmining.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import github.starfall063.chainmining.ChainMining;
import github.starfall063.chainmining.ChainMiningConfig;
import github.starfall063.chainmining.network.ChainMiningNetwork;
import github.starfall063.chainmining.util.BlockMatchMode;
import github.starfall063.chainmining.util.ChainMiningStateManager;
import github.starfall063.chainmining.util.ChainShapeMode;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

import java.awt.Color;
import java.util.List;

public final class ChainMiningClient {
    private static final KeyMapping ENABLE = new KeyMapping(
            "key.chainmining.enable",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_GRAVE_ACCENT,
            "key.categories.chainmining"
    );

    private static ClientSnapshot lastSent;

    private ChainMiningClient() {
    }

    @SuppressWarnings("removal")
    @EventBusSubscriber(modid = ChainMining.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        private ModEvents() {
        }

        @SubscribeEvent
        public static void registerKeys(RegisterKeyMappingsEvent event) {
            event.register(ENABLE);
        }
    }

    @EventBusSubscriber(modid = ChainMining.MOD_ID, value = Dist.CLIENT)
    public static final class GameEvents {
        private GameEvents() {
        }

        @SubscribeEvent
        public static void clientTick(ClientTickEvent.Post event) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null || minecraft.level == null) {
                lastSent = null;
                ChainMiningStateManager.setClientEnabled(false);
                return;
            }

            boolean enabled = ENABLE.isDown();
            ChainMiningStateManager.setClientEnabled(enabled);
            BlockPos target = null;
            Direction face = Direction.UP;
            if (minecraft.hitResult instanceof BlockHitResult blockHit) {
                target = blockHit.getBlockPos();
                face = blockHit.getDirection();
            }

            ClientSnapshot snapshot = new ClientSnapshot(
                    enabled,
                    ChainShapeMode.fromName(ChainMiningConfig.CLIENT.shape.get()),
                    BlockMatchMode.fromName(ChainMiningConfig.CLIENT.matchMode.get()),
                    ChainMiningConfig.CLIENT.neighborRange.get(),
                    face,
                    target
            );
            if (!snapshot.equals(lastSent)) {
                lastSent = snapshot;
                ChainMiningNetwork.sendState(new ChainMiningNetwork.StatePayload(
                        snapshot.enabled, snapshot.shape, snapshot.matchMode, snapshot.range, snapshot.face, snapshot.target
                ));
            }
        }

        @SubscribeEvent
        public static void mouseScroll(InputEvent.MouseScrollingEvent event) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null || !ChainMiningStateManager.isClientEnabled() || !minecraft.options.keyShift.isDown()) return;
            double wheel = event.getScrollDeltaY();
            if (wheel == 0D) return;

            if (Screen.hasControlDown()) {
                BlockMatchMode current = BlockMatchMode.fromName(ChainMiningConfig.CLIENT.matchMode.get());
                BlockMatchMode next = wheel > 0D ? current.previous() : current.next();
                ChainMiningConfig.CLIENT.matchMode.set(next.getSerializedName());
                status(Component.translatable("message.chainmining.match_mode", Component.translatable(next.getTranslationKey())));
            } else if (Screen.hasAltDown()) {
                int current = ChainMiningConfig.CLIENT.neighborRange.get();
                int next = wheel > 0D ? current - 1 : current + 1;
                if (next < 1) next = 5;
                if (next > 5) next = 1;
                ChainMiningConfig.CLIENT.neighborRange.set(next);
                status(Component.translatable("message.chainmining.range", next));
            } else {
                ChainShapeMode current = ChainShapeMode.fromName(ChainMiningConfig.CLIENT.shape.get());
                ChainShapeMode next = wheel > 0D ? current.previous() : current.next();
                ChainMiningConfig.CLIENT.shape.set(next.getSerializedName());
                status(Component.translatable("message.chainmining.shape", Component.translatable(next.getTranslationKey())));
            }
            lastSent = null;
            event.setCanceled(true);
        }

        @SubscribeEvent
        public static void renderHud(RenderGuiEvent.Post event) {
            if (!ChainMiningStateManager.isClientEnabled()) return;
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null || minecraft.options.hideGui) return;

            BlockMatchMode mode = BlockMatchMode.fromName(ChainMiningConfig.CLIENT.matchMode.get());
            ChainShapeMode shape = ChainShapeMode.fromName(ChainMiningConfig.CLIENT.shape.get());
            List<Component> lines = List.of(
                    Component.translatable(mode.getTranslationKey()).append(" / ").append(Component.translatable(shape.getTranslationKey())),
                    Component.translatable("overlay.chainmining.info", Component.translatable(mode.getTranslationKey()), ChainMiningConfig.CLIENT.neighborRange.get()),
                    previewText()
            );

            GuiGraphics graphics = event.getGuiGraphics();
            boolean right = ChainMiningConfig.CLIENT.hudPosition.get().toLowerCase().contains("right");
            int y = 6;
            for (Component line : lines) {
                if (line.getString().isEmpty()) continue;
                int x = right ? graphics.guiWidth() - minecraft.font.width(line) - 6 : 6;
                graphics.drawString(minecraft.font, line, x, y, 0xFFFFFFFF, true);
                y += minecraft.font.lineHeight + 2;
            }
        }

        @SubscribeEvent
        public static void renderPreview(RenderLevelStageEvent event) {
            if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
            if (!ChainMiningStateManager.isClientEnabled() || !ChainMiningConfig.CLIENT.enablePreview.get()) return;
            List<BlockPos> blocks = ChainMiningStateManager.previewBlocks();
            if (blocks.isEmpty()) return;

            int limit = Math.min(blocks.size(), ChainMiningConfig.CLIENT.previewRenderLimit.get());
            int color = previewColor();
            float red = ((color >> 16) & 0xFF) / 255F;
            float green = ((color >> 8) & 0xFF) / 255F;
            float blue = (color & 0xFF) / 255F;
            float alpha = ((color >>> 24) & 0xFF) / 255F;

            PoseStack poseStack = event.getPoseStack();
            var camera = event.getCamera().getPosition();
            poseStack.pushPose();
            poseStack.translate(-camera.x, -camera.y, -camera.z);
            MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
            VertexConsumer consumer = buffers.getBuffer(RenderType.lines());
            for (int i = 0; i < limit; i++) {
                BlockPos pos = blocks.get(i);
                LevelRenderer.renderLineBox(poseStack, consumer,
                        pos.getX() + 0.002D, pos.getY() + 0.002D, pos.getZ() + 0.002D,
                        pos.getX() + 0.998D, pos.getY() + 0.998D, pos.getZ() + 0.998D,
                        red, green, blue, alpha);
            }
            buffers.endBatch(RenderType.lines());
            poseStack.popPose();
        }
    }

    private static Component previewText() {
        int total = ChainMiningStateManager.previewTotal();
        if (total <= 0) return Component.empty();
        if (!ChainMiningConfig.CLIENT.enablePreview.get()) {
            return Component.translatable("overlay.chainmining.disabled", total);
        }
        int rendered = Math.min(ChainMiningStateManager.previewBlocks().size(), ChainMiningConfig.CLIENT.previewRenderLimit.get());
        return Component.translatable("overlay.chainmining.count", total, rendered, Math.max(0, total - rendered));
    }

    private static int previewColor() {
        String configured = ChainMiningConfig.CLIENT.previewColor.get().trim();
        if ("rainbow".equalsIgnoreCase(configured)) {
            return 0xFF000000 | Color.HSBtoRGB((System.currentTimeMillis() % 3000L) / 3000F, 1F, 1F);
        }
        try {
            return (int) Long.parseUnsignedLong(configured, 16);
        } catch (NumberFormatException ignored) {
            return 0xFFE65CEB;
        }
    }

    private static void status(Component component) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) minecraft.player.displayClientMessage(component, true);
    }

    private record ClientSnapshot(boolean enabled, ChainShapeMode shape, BlockMatchMode matchMode, int range,
                                  Direction face, BlockPos target) {
    }
}
