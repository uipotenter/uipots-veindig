package uipot.veindig.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import uipot.veindig.UipotSVeindig;
import uipot.veindig.VeindigConfig;

import java.util.List;

public class UipotSVeindigClient implements ClientModInitializer {
    private static KeyMapping veindigKey;
    private static boolean wasPressed = false;
    private static boolean showingHud = false;

    @Override
    public void onInitializeClient() {
// keybind
        KeyMapping.Category category = KeyMapping.Category.register(UipotSVeindig.id("main"));
        veindigKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.uipots-veindig.activate",
                InputConstants.KEY_GRAVE,
                category
        ));

// send keybind to server
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null || client.getConnection() == null) {
                wasPressed = false;
                showingHud = false;
                return;
            }

            boolean isPressed = veindigKey.isDown();
            if (isPressed != wasPressed) {
                wasPressed = isPressed;
                ClientPlayNetworking.send(new UipotSVeindig.VeindigStatePayload(isPressed));
            }

            int count = 0;
            if (isPressed
                    && !client.player.isCreative()
                    && (!client.player.getMainHandItem().isEmpty() || VeindigConfig.INSTANCE.allowEmptyHand)
                    && VeindigConfig.INSTANCE.maxBlocks > 1
                    && client.hitResult instanceof BlockHitResult hitResult
                    && hitResult.getType() == HitResult.Type.BLOCK) {

                BlockPos origin = hitResult.getBlockPos();
                Block targetBlock = client.level.getBlockState(origin).getBlock();
                if (VeindigConfig.INSTANCE.isBlockAllowed(targetBlock)) {
                    count = UipotSVeindig.findConnectedBlocks(client.level, origin, targetBlock, VeindigConfig.INSTANCE.maxBlocks).size() + 1;
                }
            }

            if (count > 0) {
                int r = Math.clamp(VeindigConfig.INSTANCE.highlightRed, 0, 255);
                int g = Math.clamp(VeindigConfig.INSTANCE.highlightGreen, 0, 255);
                int b = Math.clamp(VeindigConfig.INSTANCE.highlightBlue, 0, 255);
                int rgb = (r << 16) | (g << 8) | b;

                Component msg = Component.literal("Digging: " + count + " blocks")
                        .withStyle(style -> style.withColor(rgb));
                client.gui.hud.setOverlayMessage(msg, false);
                showingHud = true;
            } else if (showingHud) {
                client.gui.hud.setOverlayMessage(Component.empty(), false);
                showingHud = false;
            }
        });

// color highlight
        LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register((context, outlineRenderState) -> {
            Minecraft client = Minecraft.getInstance();
            if (client.player == null || client.level == null || !veindigKey.isDown()) {
                return true;
            }
            if (client.player.isCreative() || (client.player.getMainHandItem().isEmpty() && !VeindigConfig.INSTANCE.allowEmptyHand)) {
             return true;
            }
            if (!(client.hitResult instanceof BlockHitResult hitResult) || hitResult.getType() != HitResult.Type.BLOCK) {
                return true;
            }

            BlockPos origin = hitResult.getBlockPos();
            Block targetBlock = client.level.getBlockState(origin).getBlock();
            if (!VeindigConfig.INSTANCE.isBlockAllowed(targetBlock)) {
                return true;
            }

            int maxBlocks = VeindigConfig.INSTANCE.maxBlocks;
            if (maxBlocks <= 1) {
                return true;
            }

            List<BlockPos> blocks = UipotSVeindig.findConnectedBlocks(client.level, origin, targetBlock, maxBlocks);
            blocks.add(0, origin);

            PoseStack poseStack = context.poseStack();
            Vec3 camPos = context.levelState().cameraRenderState.pos;

// rgb from config
            int r = Math.clamp(VeindigConfig.INSTANCE.highlightRed, 0, 255);
            int g = Math.clamp(VeindigConfig.INSTANCE.highlightGreen, 0, 255);
            int b = Math.clamp(VeindigConfig.INSTANCE.highlightBlue, 0, 255);
            int color = (0xFF << 24) | (r << 16) | (g << 8) | b;

// draw shapes
            for (BlockPos pos : blocks) {
                BlockState state = client.level.getBlockState(pos);
                VoxelShape shape = state.getShape(client.level, pos);
                if (shape.isEmpty()) continue;

                poseStack.pushPose();
                poseStack.translate(
                        pos.getX() - camPos.x,
                        pos.getY() - camPos.y,
                        pos.getZ() - camPos.z
                );
                context.submitNodeCollector().submitShapeOutline(
                        poseStack,
                        shape,
                        RenderTypes.lines(),
                        color,
                        2.0f,
                        false
                );
                poseStack.popPose();
            }

            return false;
        });
    }
}