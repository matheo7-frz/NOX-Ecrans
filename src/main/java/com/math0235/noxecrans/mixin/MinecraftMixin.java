package com.math0235.noxecrans.mixin;

import com.math0235.noxecrans.client.NoxTitleScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.math0235.noxecrans.NoxEcrans;
import com.math0235.noxecrans.client.RemoteControl;

/** Remplace l'écran d'accueil de Minecraft par celui de NØX. */
@Mixin(Minecraft.class)
public class MinecraftMixin {
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen nox$remplacerMenu(Screen screen) {
        // Aussi quand le jeu revient au menu tout seul (écran "null" sans monde)
        if (screen instanceof TitleScreen || (screen == null && ((Minecraft) (Object) this).level == null)) {
            return new NoxTitleScreen();
        }
        return screen;
    }

    /** Clic gauche avec la télécommande = épisode suivant (accroupi = mode cinéma). */
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void nox$telecommandeGauche(CallbackInfoReturnable<Boolean> cir) {
        Minecraft mc = (Minecraft) (Object) this;
        if (mc.player != null && mc.player.getMainHandItem().is(NoxEcrans.TELECOMMANDE)) {
            RemoteControl.leftClick(mc);
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void nox$pasDeMinage(boolean leftClick, CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        if (mc.player != null && mc.player.getMainHandItem().is(NoxEcrans.TELECOMMANDE)) {
            ci.cancel();
        }
    }
}
