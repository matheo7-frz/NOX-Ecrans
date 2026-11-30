package com.math0235.noxecrans.mixin;

import com.math0235.noxecrans.client.NoxMusic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.MusicManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dans les menus, la musique de Minecraft laisse la place au lecteur NØX. */
@Mixin(MusicManager.class)
public class MusicManagerMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void nox$lecteurMenu(CallbackInfo ci) {
        if (NoxMusic.controlling(Minecraft.getInstance()) || com.math0235.noxecrans.client.BrowserManager.duck() > 0.5f) {
            ci.cancel();
        }
    }
}
