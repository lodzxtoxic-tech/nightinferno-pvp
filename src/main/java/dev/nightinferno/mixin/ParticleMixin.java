package dev.nightinferno.mixin;

import dev.nightinferno.Config;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleEngine.class)
public class ParticleMixin {
   @Inject(method = "add", at = @At("HEAD"), cancellable = true, require = 0)
   private void nightinferno$hide(Particle particle, CallbackInfo ci) {
      if (Config.get().p().particlesOff) {
         ci.cancel();
      }
   }
}
