package com.green.lotmcraftfixes.ability;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import com.green.lotmcraftfixes.settings.FixSettings;

public class PlantNurturingAbility extends Ability {
    public static final String ID = "plant_nurturing_ability";

    public PlantNurturingAbility(String id) {
        super(id, 1f);
        this.hasOptimalDistance = false;
        this.canBeUsedByNPC = false;
        this.doesNotIncreaseDigestion = true;
        this.hasDynamicSpirituality = true;
        // index = sequence (0..9)
        this.dynamicSpirituality = new LinkedList<>(List.of(30f, 25f, 20f, 16f, 13f, 11f, 9f, 8f, 7f, 6f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 9));
    }

    @Override
    protected float getSpiritualityCost() {
        return 6f;
    }

    // When the "Plant Nurturing" world setting is off, nobody has the ability: it disappears from menus and can't be used.
    @Override
    public boolean hasAbility(LivingEntity entity, boolean ignoreCreativeMode) {
        return FixSettings.isOn(FixSettings.PLANT_NURTURING) && super.hasAbility(entity, ignoreCreativeMode);
    }

    @Override
    public boolean canUse(LivingEntity entity, boolean hasToHaveAbility, boolean doesConsumeSpirituality, boolean isCopied) {
        return FixSettings.isOn(FixSettings.PLANT_NURTURING) && super.canUse(entity, hasToHaveAbility, doesConsumeSpirituality, isCopied);
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!FixSettings.isOn(FixSettings.PLANT_NURTURING)) return;
        if (!(level instanceof ServerLevel server)) return;

        int seq = Math.max(0, Math.min(9, AbilityUtil.getSeqWithArt(entity, this)));
        int radius = 4 + (9 - seq);
        int maxPlants = 20 + 4 * (9 - seq);

        BlockPos origin = entity.blockPosition();
        List<BlockPos> targets = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-radius, -3, -radius), origin.offset(radius, 3, radius))) {
            double dx = pos.getX() - origin.getX();
            double dz = pos.getZ() - origin.getZ();
            if (dx * dx + dz * dz > radius * radius) continue;
            if (isGrowable(server.getBlockState(pos))) targets.add(pos.immutable());
        }

        if (targets.isEmpty()) {
            if (entity instanceof ServerPlayer player) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft_fixes.plant_nurturing.none"));
            }
            return;
        }

        Collections.shuffle(targets);
        int grown = 0;
        for (BlockPos pos : targets) {
            if (grown >= maxPlants) break;
            BlockState state = server.getBlockState(pos);

            if (state.getBlock() instanceof BonemealableBlock b && b.isValidBonemealTarget(server, pos, state)) {
                if (b.isBonemealSuccess(server, server.random, pos, state)) {
                    b.performBonemeal(server, server.random, pos, state);
                }
            } else if (state.isRandomlyTicking()) {
                for (int i = 0; i < 4; i++) {
                    BlockState current = server.getBlockState(pos);
                    if (!current.isRandomlyTicking()) break;
                    current.randomTick(server, pos, server.random);
                }
            }

            grown++;
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 2, 0.25, 0.2, 0.25, 0);
        }

        server.playSound(null, origin, SoundEvents.BONE_MEAL_USE, SoundSource.PLAYERS, 1f, 1f);
    }

    private static boolean isGrowable(BlockState state) {
        return state.is(BlockTags.CROPS) || state.is(BlockTags.SAPLINGS)
                || state.is(Blocks.SUGAR_CANE) || state.is(Blocks.CACTUS)
                || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.COCOA)
                || state.is(Blocks.NETHER_WART) || state.is(Blocks.BAMBOO) || state.is(Blocks.KELP);
    }
}