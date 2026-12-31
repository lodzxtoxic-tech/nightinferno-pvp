package dev.nightinferno;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class Combat {
   static LivingEntity target;
   static final List<Player> visible = new ArrayList<>();
   static int combo;
   static int kills;
   private static LivingEntity struck;
   static long lastHit;
   static long targetSeen;
   static long critUntil;
   private static LivingEntity pending;
   private static int pendingTicks;
   private static int lastHurtTime;
   private static int ticks;
   private static boolean pendingCrit;
   private static float lastOwnHealth;

   static void attacked(LocalPlayer me, LivingEntity e) {
      target = e;
      targetSeen = System.currentTimeMillis();
      pending = e;
      struck = e;
      pendingTicks = 12;
      lastHurtTime = e.hurtTime;
      pendingCrit = me.fallDistance > 0.0
         && !me.onGround()
         && !me.isInWater()
         && !me.onClimbable()
         && !me.isSprinting()
         && me.getAttackStrengthScale(0.5F) > 0.9F;
   }

   static void tick(Minecraft mc) {
      LocalPlayer me = mc.player;
      if (me != null && mc.level != null) {
         long now = System.currentTimeMillis();
         if (pending != null) {
            if (pending.hurtTime > lastHurtTime) {
               combo++;
               lastHit = now;
               if (pendingCrit) {
                  critUntil = now + 800L;
               }

               if (Config.get().p().hitSound) {
                  Extras.play(me, Config.get().p().sound, pendingCrit ? 1.4F : 1.0F);
               }

               pending = null;
            } else {
               lastHurtTime = pending.hurtTime;
               if (--pendingTicks <= 0) {
                  pending = null;
               }
            }
         }

         if (struck != null) {
            if (struck.isDeadOrDying() && now - targetSeen < 3000L) {
               kills++;
               if (Config.get().p().killSound) {
                  me.playSound(SoundEvents.PLAYER_LEVELUP, 0.7F, 1.2F);
               }

               struck = null;
            } else if (struck.isRemoved() || now - targetSeen > 5000L) {
               struck = null;
            }
         }

         float hp = me.getHealth();
         if (hp < lastOwnHealth || now - lastHit > 3000L) {
            combo = 0;
         }

         lastOwnHealth = hp;
         if (target != null && (target.isRemoved() || !target.isAlive() || now - targetSeen > 5000L)) {
            target = null;
         }

         if (++ticks % 2 == 0) {
            visible.clear();
            int range = Config.get().p().range;
            LivingEntity aimed = null;
            double best = 0.985;

            for (Player other : mc.level.players()) {
               if (other != me
                  && !other.isInvisible()
                  && !other.isSpectator()
                  && other.isAlive()
                  && !(me.distanceTo(other) > range)
                  && me.hasLineOfSight(other)) {
                  visible.add(other);
                  Vec3 to = other.getEyePosition(1.0F).add(0.0, -0.5, 0.0).subtract(me.getEyePosition(1.0F)).normalize();
                  double dot = to.dot(me.getViewVector(1.0F));
                  if (dot > best) {
                     best = dot;
                     aimed = other;
                  }
               }
            }

            if (aimed != null) {
               target = aimed;
               targetSeen = now;
            }
         }
      } else {
         reset();
      }
   }

   static void reset() {
      target = null;
      pending = null;
      struck = null;
      kills = 0;
      visible.clear();
      combo = 0;
      critUntil = 0L;
      lastHit = 0L;
   }
}
