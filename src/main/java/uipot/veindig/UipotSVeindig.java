package uipot.veindig;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.minecraft.world.level.Level;

import java.util.*;

public class UipotSVeindig implements ModInitializer {
    public static final String MOD_ID = "uipots-veindig";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final Set<UUID> ACTIVE_PLAYERS = new HashSet<>();
    private static final Set<UUID> CURRENTLY_MINING = new HashSet<>();
    private static final Set<UUID> CURRENTLY_USING = new HashSet<>();

// key?
    public record VeindigStatePayload(boolean active) implements CustomPacketPayload {
        public static final Type<VeindigStatePayload> TYPE = new Type<>(id("veindig_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, VeindigStatePayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, VeindigStatePayload::active,
                VeindigStatePayload::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    @Override
    public void onInitialize() {
        VeindigConfig.load();
        LOGGER.info("VeinDig... will dig");

// register, cleaning etc
        PayloadTypeRegistry.serverboundPlay().register(VeindigStatePayload.TYPE, VeindigStatePayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(VeindigStatePayload.TYPE, (payload, context) -> {
            context.server().execute(() -> {
                UUID uuid = context.player().getUUID();
                if (payload.active()) {
                    ACTIVE_PLAYERS.add(uuid);
                } else {
                    ACTIVE_PLAYERS.remove(uuid);
                }
            });
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID uuid = handler.getPlayer().getUUID();
            ACTIVE_PLAYERS.remove(uuid);
            CURRENTLY_MINING.remove(uuid);
            CURRENTLY_USING.remove(uuid);
        });

// 2 durability - stop
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (player.isCreative() || !VeindigConfig.INSTANCE.preventToolBreak) {
                return true;
            }
            if (!ACTIVE_PLAYERS.contains(player.getUUID())) {
                return true;
            }
            ItemStack tool = player.getMainHandItem();
            if (tool.isDamageableItem() && (tool.getMaxDamage() - tool.getDamageValue() <= 2)) {
                return false;
            }
            return true;
        });

// veindig or no
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!(world instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
                return;
            }
// creative?
            if (serverPlayer.isCreative()) {
                return;
            }

            UUID uuid = serverPlayer.getUUID();
            if (CURRENTLY_MINING.contains(uuid) || !ACTIVE_PLAYERS.contains(uuid)) {
                return;
            }

// hand?
            ItemStack heldItem = serverPlayer.getMainHandItem();
            if (heldItem.isEmpty() && !VeindigConfig.INSTANCE.allowEmptyHand) {
                return;
            }

// bl and wl
            Block targetBlock = state.getBlock();
            if (!VeindigConfig.INSTANCE.isBlockAllowed(targetBlock)) {
                return;
            }

            int maxBlocks = VeindigConfig.INSTANCE.maxBlocks;
            if (maxBlocks <= 1) {
                return;
            }

            CURRENTLY_MINING.add(uuid);
            try {
                mineVein(serverLevel, serverPlayer, pos, targetBlock, heldItem, maxBlocks);
            } finally {
                CURRENTLY_MINING.remove(uuid);
            }
        });

// rmb click
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!VeindigConfig.INSTANCE.enableRightClick) {
                return InteractionResult.PASS;
            }
            if (!(world instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
                return InteractionResult.PASS;
            }
            if (hand != InteractionHand.MAIN_HAND) {
                return InteractionResult.PASS;
            }

            UUID uuid = serverPlayer.getUUID();
            if (CURRENTLY_USING.contains(uuid) || !ACTIVE_PLAYERS.contains(uuid)) {
                return InteractionResult.PASS;
            }

            BlockPos origin = hitResult.getBlockPos();
            Block targetBlock = serverLevel.getBlockState(origin).getBlock();

            if (!VeindigConfig.INSTANCE.isBlockAllowed(targetBlock)) {
                return InteractionResult.PASS;
            }

            int maxBlocks = VeindigConfig.INSTANCE.maxBlocks;
            if (maxBlocks <= 1) {
                return InteractionResult.PASS;
            }

            List<BlockPos> neighbors = findConnectedBlocks(serverLevel, origin, targetBlock, maxBlocks);
            if (neighbors.isEmpty()) {
                return InteractionResult.PASS;
            }

            CURRENTLY_USING.add(uuid);
            try {
                double durabilityBuffer = 0.0;
                double hungerMult = VeindigConfig.INSTANCE.hungerMultiplier;
                double durabilityMult = VeindigConfig.INSTANCE.durabilityMultiplier;

                for (BlockPos targetPos : neighbors) {
                    BlockState currentState = serverLevel.getBlockState(targetPos);
                    if (!isSameTargetBlock(currentState, targetBlock)) continue;

                    if (!serverPlayer.isCreative() && hungerMult > 0 && serverPlayer.getFoodData().getFoodLevel() <= 0) {
                        break;
                    }

                    ItemStack held = serverPlayer.getItemInHand(hand);
                    boolean isDamageable = !held.isEmpty() && held.isDamageableItem();
                    int damageBefore = isDamageable ? held.getDamageValue() : 0;

                    if (!serverPlayer.isCreative() && isDamageable && VeindigConfig.INSTANCE.preventToolBreak) {
                        if (held.getMaxDamage() - damageBefore <= 2) {
                            break;
                        }
                    }

                    BlockHitResult subHit = new BlockHitResult(
                            Vec3.atCenterOf(targetPos),
                            hitResult.getDirection(),
                            targetPos,
                            hitResult.isInside()
                    );

                    boolean actionConsumed = false;
                    InteractionResult itemRes = currentState.useItemOn(held, serverLevel, serverPlayer, hand, subHit);
                    if (itemRes.consumesAction()) {
                        actionConsumed = true;
                    } else {
                        InteractionResult toolRes = held.useOn(new UseOnContext(serverPlayer, hand, subHit));
                        if (toolRes.consumesAction()) {
                            actionConsumed = true;
                        } else {
                            InteractionResult emptyRes = currentState.useWithoutItem(serverLevel, serverPlayer, subHit);
                            if (emptyRes.consumesAction()) {
                                actionConsumed = true;
                            }
                        }
                    }

                    if (!actionConsumed) {
                        continue;
                    }

// food
                    if (!serverPlayer.isCreative() && hungerMult > 0) {
                        serverPlayer.causeFoodExhaustion((float) (0.005 * hungerMult));
                    }

// durability
                    if (!serverPlayer.isCreative() && isDamageable) {
                        int damageAfter = held.isEmpty() ? held.getMaxDamage() : held.getDamageValue();
                        int vanillaDamageTaken = damageAfter - damageBefore;

                        if (vanillaDamageTaken > 0) {
                            held.setDamageValue(damageBefore);

                            if (durabilityMult > 0) {
                                durabilityBuffer += durabilityMult;
                                int damageToApply = (int) durabilityBuffer;
                                if (damageToApply > 0) {
                                    durabilityBuffer -= damageToApply;
                                    int maxDamage = held.getMaxDamage();
                                    int nextDamage = damageBefore + damageToApply;

                                    if (VeindigConfig.INSTANCE.preventToolBreak && nextDamage >= maxDamage - 2) {
                                        held.setDamageValue(maxDamage - 2);
                                        break;
                                    }

                                    if (nextDamage >= maxDamage) {
                                        held.hurtAndBreak(damageToApply, serverPlayer, EquipmentSlot.MAINHAND);
                                        break;
                                    } else {
                                        held.setDamageValue(nextDamage);
                                    }
                                }
                            }
                        }
                    }
                }
            } finally {
                CURRENTLY_USING.remove(uuid);
            }

            return InteractionResult.PASS;
        });
    }

// 3x3x3 search
    public static List<BlockPos> findConnectedBlocks(Level level, BlockPos origin, Block targetBlock, int maxBlocks) {
        Queue<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        List<BlockPos> toBreak = new ArrayList<>();

        queue.add(origin);
        visited.add(origin);

        while (!queue.isEmpty() && (toBreak.size() + 1) < maxBlocks) {
            BlockPos current = queue.poll();

            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;

                        BlockPos neighbor = current.offset(dx, dy, dz);
                        if (visited.contains(neighbor)) continue;
                        visited.add(neighbor);

                        BlockState neighborState = level.getBlockState(neighbor);
                        if (isSameTargetBlock(neighborState, targetBlock)) {
                            toBreak.add(neighbor);
                            queue.add(neighbor);

                            if ((toBreak.size() + 1) >= maxBlocks) {
                                return toBreak;
                            }
                        }
                    }
                }
            }
        }
        return toBreak;
    }

    public static boolean isSameTargetBlock(BlockState state, Block targetBlock) {
        if (state.is(targetBlock)) {
            return true;
        }
        boolean targetIsCaveVines = (targetBlock == Blocks.CAVE_VINES || targetBlock == Blocks.CAVE_VINES_PLANT);
        if (targetIsCaveVines) {
            return state.is(Blocks.CAVE_VINES) || state.is(Blocks.CAVE_VINES_PLANT);
        }
        return false;
    }

    private void mineVein(ServerLevel level, ServerPlayer player, BlockPos origin, Block targetBlock, ItemStack tool, int maxBlocks) {
        List<BlockPos> toBreak = findConnectedBlocks(level, origin, targetBlock, maxBlocks);
        List<ItemStack> collectedDrops = new ArrayList<>();

        double durabilityBuffer = 0.0;
        double hungerMult = VeindigConfig.INSTANCE.hungerMultiplier;
        double durabilityMult = VeindigConfig.INSTANCE.durabilityMultiplier;

        boolean startedWithTool = !tool.isEmpty();

        for (BlockPos targetPos : toBreak) {
            if (startedWithTool && tool.isEmpty()) break;

// 2 durability - stop
            if (tool.isDamageableItem() && VeindigConfig.INSTANCE.preventToolBreak) {
                int remaining = tool.getMaxDamage() - tool.getDamageValue();
                if (remaining <= 2) {
                    break;
                }
            }

// 0 hunger - stop
            if (hungerMult > 0 && player.getFoodData().getFoodLevel() <= 0) {
                break;
            }

            BlockState blockState = level.getBlockState(targetPos);
            if (!blockState.is(targetBlock)) continue;

            BlockEntity blockEntity = level.getBlockEntity(targetPos);

// merge drops
            if (player.hasCorrectToolForDrops(blockState)) {
                List<ItemStack> drops = Block.getDrops(blockState, level, targetPos, blockEntity, player, tool);
                for (ItemStack drop : drops) {
                    mergeStack(collectedDrops, drop);
                }
            }
            blockState.spawnAfterBreak(level, targetPos, tool, true);

            level.removeBlock(targetPos, false);
            player.awardStat(Stats.BLOCK_MINED.get(targetBlock));

// food
            if (hungerMult > 0) {
                player.causeFoodExhaustion((float) (0.005 * hungerMult));
            }

// durability
            if (tool.isDamageableItem() && durabilityMult > 0) {
                float destroySpeed = blockState.getDestroySpeed(level, targetPos);
                if (destroySpeed > 0.0F) {
                    durabilityBuffer += durabilityMult;
                    int damageToApply = (int) durabilityBuffer;
                    if (damageToApply > 0) {
                        durabilityBuffer -= damageToApply;
                        int maxDamage = tool.getMaxDamage();
                        int currentDamage = tool.getDamageValue();
                        int nextDamage = currentDamage + damageToApply;

                        if (VeindigConfig.INSTANCE.preventToolBreak && nextDamage >= maxDamage - 2) {
                            tool.setDamageValue(maxDamage - 2);
                            break;
                        }

                        if (nextDamage >= maxDamage) {
                            tool.hurtAndBreak(damageToApply, player, EquipmentSlot.MAINHAND);
                            break;
                        } else {
                            tool.setDamageValue(nextDamage);
                        }
                    }
                }
            }
        }

// where drop
        for (ItemStack stack : collectedDrops) {
            Block.popResource(level, origin, stack);
        }

// tool broken remove
        if (tool.isEmpty()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
    }

// stack items
    private void mergeStack(List<ItemStack> list, ItemStack incoming) {
        if (incoming.isEmpty()) return;
        for (ItemStack existing : list) {
            if (ItemStack.isSameItemSameComponents(existing, incoming) && existing.getCount() < existing.getMaxStackSize()) {
                int space = existing.getMaxStackSize() - existing.getCount();
                int toAdd = Math.min(space, incoming.getCount());
                existing.grow(toAdd);
                incoming.shrink(toAdd);
                if (incoming.isEmpty()) return;
            }
        }
        if (!incoming.isEmpty()) {
            list.add(incoming.copy());
        }
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}