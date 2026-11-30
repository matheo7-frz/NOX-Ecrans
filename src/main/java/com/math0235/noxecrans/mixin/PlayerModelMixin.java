package com.math0235.noxecrans.mixin;

import com.math0235.noxecrans.client.Emotes;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fait danser le personnage quand il fait une emote. */
@Mixin(PlayerModel.class)
public class PlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void nox$emote(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                           float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (Emotes.isEmoting(entity.getUUID())) {
            Emotes.animate((PlayerModel<?>) (Object) this, entity, ageInTicks);
        }
    }
}
