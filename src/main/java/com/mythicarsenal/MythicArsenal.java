package com.mythicarsenal;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;

/**
 * Mythic Arsenal - three legendary weapons:
 *   Stormbreaker  - chain lightning on hit, Thunder Dash on right-click
 *   Voidreaper    - life steal on hit, Singularity (black hole) on right-click
 *   Phoenix Edge  - fire burst on hit, Inferno Nova (fire ring) on right-click
 */
public class MythicArsenal implements ModInitializer {

    public static final String MOD_ID = "mythicarsenal";

    @Override
    public void onInitialize() {
        ModItems.initialize();
        Fx.init();
        AttackEntityCallback.EVENT.register(Abilities::onAttack);
    }
}
