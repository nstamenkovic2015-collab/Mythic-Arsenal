package com.mythicarsenal;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** Base class: right-click ability with a cooldown, plus a fancy tooltip. */
public abstract class WeaponItem extends Item {

    private final int cooldownTicks;
    private final String[] lore;

    protected WeaponItem(Properties settings, int cooldownTicks, String... lore) {
        super(settings);
        this.cooldownTicks = cooldownTicks;
        this.lore = lore;
    }

    protected abstract void ability(ServerLevel level, Player player);

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        ability((ServerLevel) level, player);
        player.getCooldowns().addCooldown(stack, cooldownTicks);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay displayComponent,
                                Consumer<Component> textConsumer, TooltipFlag type) {
        for (String line : lore) textConsumer.accept(Component.literal(line));
        textConsumer.accept(Component.literal("Cooldown: " + (cooldownTicks / 20) + "s").withStyle(ChatFormatting.DARK_GRAY));
    }

    // ------------------------------------------------------------------ the three weapons

    public static class Stormbreaker extends WeaponItem {
        public Stormbreaker(Properties s) {
            super(s, 80,
                    "§b⚡ Chain Lightning §7- full hits arc to 3 nearby foes",
                    "§b⚡ Thunder Dash §7(right-click) - dash forward",
                    "§7  and land with a thunderclap");
        }

        @Override
        protected void ability(ServerLevel level, Player player) {
            Abilities.thunderDash(level, player);
        }
    }

    public static class Voidreaper extends WeaponItem {
        public Voidreaper(Properties s) {
            super(s, 200,
                    "§5☠ Soul Harvest §7- full hits steal life and wither",
                    "§5☠ Singularity §7(right-click) - summon a black hole",
                    "§7  that drags enemies in, then detonates");
        }

        @Override
        protected void ability(ServerLevel level, Player player) {
            Abilities.singularity(level, player);
        }
    }

    public static class PhoenixEdge extends WeaponItem {
        public PhoenixEdge(Properties s) {
            super(s, 120,
                    "§6☀ Phoenix Flame §7- full hits burst into fire",
                    "§6☀ Inferno Nova §7(right-click) - a ring of fire",
                    "§7  explodes outward and you rise from the ashes");
        }

        @Override
        protected void ability(ServerLevel level, Player player) {
            Abilities.infernoNova(level, player);
        }
    }
}
