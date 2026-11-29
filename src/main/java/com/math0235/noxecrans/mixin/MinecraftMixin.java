package com.math0235.noxecrans.mixin;

import com.math0235.noxecrans.client.NoxTitleScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Remplace l'écran d'accueil de Minecraft par celui de NØX. */
@Mixin(Minecraft.class)
public class MinecraftMixin {
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen nox$remplacerMenu(Screen screen) {
        if (screen instanceof TitleScreen) {
            return new NoxTitleScreen();
        }
        return screen;
    }
}
