package com.math0235.noxecrans.mixin;

import com.math0235.noxecrans.client.BrowserManager;
import net.minecraft.client.Options;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Pendant un film, la musique et les bruits du jeu deviennent presque muets : on n'entend que la télé. */
@Mixin(Options.class)
public class OptionsMixin {
    @Inject(method = "getSoundSourceVolume", at = @At("RETURN"), cancellable = true)
    private void nox$baisserPendantFilm(SoundSource source, CallbackInfoReturnable<Float> cir) {
        float d = BrowserManager.duck();
        if (d > 0f && source != SoundSource.MASTER && source != SoundSource.RECORDS) {
            cir.setReturnValue(cir.getReturnValue() * (1f - 0.97f * d));
        }
    }
}
