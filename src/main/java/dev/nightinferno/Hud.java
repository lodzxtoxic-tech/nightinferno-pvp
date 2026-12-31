package dev.nightinferno;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class Hud {
   private static final ArrayDeque<Long> left = new ArrayDeque<>();
   private static final ArrayDeque<Long> right = new ArrayDeque<>();
   private static boolean leftWas;
   private static boolean rightWas;
   private static final long[] frames = new long[240];
   private static int frame;
   private static long lastNanos;
   private static long statsAt;
   private static String frameText = "";

   static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
      Minecraft mc = Minecraft.getInstance();
      Config c = Config.get();
      sample(mc);
      if (mc.player != null && mc.level != null && !mc.gui.hud.isHidden() && c.hud) {
         Config.Profile p = c.p();
         if (p.nameHealth && !c.minimal && mc.options.getCameraType().isFirstPerson()) {
            labels(g, mc, p, delta);
         }

         if (p.highlight && mc.options.getCameraType().isFirstPerson()) {
            highlight(g, mc, delta);
         }

         if (p.lowHp && mc.player.getHealth() <= 6.0F) {
            int alpha = 40 + (int)(40.0 * (1.0 + Math.sin(System.currentTimeMillis() / 180.0)));
            int red = alpha << 24 | 0xFF2030;
            g.fill(0, 0, g.guiWidth(), 6, red);
            g.fill(0, g.guiHeight() - 6, g.guiWidth(), g.guiHeight(), red);
            g.fill(0, 6, 6, g.guiHeight() - 6, red);
            g.fill(g.guiWidth() - 6, 6, g.guiWidth(), g.guiHeight() - 6, red);
         }

         feedback(g, mc, p);

         for (Config.Element e : Config.Element.values()) {
            Config.Box b = p.boxes.get(e);
            if (b.on && (!c.minimal || e == Config.Element.FPS || e == Config.Element.TARGET)) {
               List<String> lines = lines(mc, e);
               if (!lines.isEmpty()) {
                  box(g, mc, p, b, lines);
               }
            }
         }
      }
   }

   static int[] box(GuiGraphicsExtractor g, Minecraft mc, Config.Profile p, Config.Box b, List<String> lines) {
      int w = 8;

      for (String s : lines) {
         w = Math.max(w, mc.font.width(s) + 8);
      }

      int h = lines.size() * 10 + 5;
      int sw = (int)(w * b.scale);
      int sh = (int)(h * b.scale);
      int x = Math.clamp((long)((int)(b.x * g.guiWidth())), 0, Math.max(0, g.guiWidth() - sw));
      int y = Math.clamp((long)((int)(b.y * g.guiHeight())), 0, Math.max(0, g.guiHeight() - sh));
      g.pose().pushMatrix();
      float in = Math.min(1.0F, (System.currentTimeMillis() - Extras.START) / 600.0F);
      g.pose().translate(x - (1.0F - in) * (1.0F - in) * 80.0F, y);
      g.pose().scale(b.scale, b.scale);
      g.fill(0, 0, w, h, 0xC00D1018);
      if (p.aura) {
         Extras.aura(g, 0, 0, w, h, (int)(b.y * 1000));
      } else {
         g.fill(0, 0, 2, h, 0xFF000000 | p.accent);
      }

      for (int i = 0; i < lines.size(); i++) {
         g.text(mc.font, lines.get(i), 5, 3 + i * 10, -1, true);
      }

      g.pose().popMatrix();
      return new int[]{x, y, sw, sh};
   }

   private static void sample(Minecraft mc) {
      long now = System.nanoTime();
      if (lastNanos != 0L) {
         frames[frame++ % frames.length] = now - lastNanos;
      }

      lastNanos = now;
      if (now - statsAt > 500000000L && frame >= frames.length) {
         statsAt = now;
         long[] copy = (long[])frames.clone();
         Arrays.sort(copy);
         frameText = String.format(Locale.ROOT, "%.1f ms (slow 1%%: %.1f)", copy[copy.length / 2] / 1000000.0, copy[copy.length * 99 / 100] / 1000000.0);
      }

      boolean l = mc.options.keyAttack.isDown();
      boolean r = mc.options.keyUse.isDown();
      if (l && !leftWas) {
         left.add(now);
      }

      if (r && !rightWas) {
         right.add(now);
      }

      leftWas = l;
      rightWas = r;

      while (!left.isEmpty() && now - left.peek() > 1000000000L) {
         left.poll();
      }

      while (!right.isEmpty() && now - right.peek() > 1000000000L) {
         right.poll();
      }
   }

   private static List<String> lines(Minecraft mc, Config.Element e) {
      LocalPlayer me = mc.player;
      List<String> out = new ArrayList<>();
      switch (e) {
         case FPS:
            out.add("FPS " + mc.getFps());
            if (!frameText.isEmpty()) {
               out.add(frameText);
            }
            break;
         case PING:
            PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(me.getUUID());
            if (info != null) {
               out.add("Ping " + info.getLatency() + " ms");
            }
            break;
         case CPS:
            out.add("CPS " + left.size() + " | " + right.size());
            break;
         case COORDS:
            out.add(String.format(Locale.ROOT, "XYZ %.0f %.0f %.0f", me.getX(), me.getY(), me.getZ()));
            break;
         case MODE:
            out.add(Config.get().mode + " / FPS " + Config.get().p().fps);
            break;
         case DIRECTION:
            out.add(me.getDirection().getName().toUpperCase(Locale.ROOT));
            break;
         case KILLS:
            out.add("Kills " + Combat.kills);
            break;
         case SESSION:
            long s0 = (System.currentTimeMillis() - Extras.START) / 1000L;
            out.add(String.format(Locale.ROOT, "Time %d:%02d", s0 / 60L, s0 % 60L));
            break;
         case TOTEMS:
            int n = 0;

            for (int i = 0; i < me.getInventory().getContainerSize(); i++) {
               ItemStack s = me.getInventory().getItem(i);
               if (s.is(Items.TOTEM_OF_UNDYING)) {
                  n += s.getCount();
               }
            }

            out.add("Totems " + n);
            break;
         case ARMOR:
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
               ItemStack s = me.getItemBySlot(slot);
               if (!s.isEmpty()) {
                  String d = s.isDamageableItem() ? " " + (s.getMaxDamage() - s.getDamageValue()) + "/" + s.getMaxDamage() : "";
                  out.add(s.getHoverName().getString() + d);
               }
            }
            break;
         case EFFECTS:
            for (MobEffectInstance fx : me.getActiveEffects()) {
               int sec = fx.getDuration() / 20;
               String time = fx.isInfiniteDuration() ? "inf" : String.format(Locale.ROOT, "%d:%02d", sec / 60, sec % 60);
               out.add(((MobEffect)fx.getEffect().value()).getDisplayName().getString() + " " + (fx.getAmplifier() + 1) + " " + time);
            }
            break;
         case COMBO:
            if (Combat.combo > 0) {
               out.add(String.format(Locale.ROOT, "Combo %d  (%.1fs)", Combat.combo, (System.currentTimeMillis() - Combat.lastHit) / 1000.0));
            }
            break;
         case TARGET:
            LivingEntity t = Combat.target;
            if (t != null) {
               out.add(t.getName().getString());
               out.add(hp(t) + String.format(Locale.ROOT, "  %.1f m", me.distanceTo(t)));
               out.add("Armor " + t.getArmorValue());
            }
            break;
         case KEYS:
            out.add("    " + key(mc.options.keyUp.isDown(), "W"));
            out.add(key(mc.options.keyLeft.isDown(), "A") + " " + key(mc.options.keyDown.isDown(), "S") + " " + key(mc.options.keyRight.isDown(), "D"));
            out.add(key(leftWas, "LMB") + " " + key(rightWas, "RMB") + " " + key(mc.options.keyJump.isDown(), "JMP"));
      }

      return out;
   }

   private static String key(boolean down, String name) {
      return down ? "[" + name + "]" : " " + name + " ";
   }

   private static String hp(LivingEntity t) {
      String s = String.format(Locale.ROOT, "%.0f/%.0f HP", Math.ceil(t.getHealth()), t.getMaxHealth());
      return t.getAbsorptionAmount() > 0.0F ? s + " +" + (int)Math.ceil(t.getAbsorptionAmount()) : s;
   }

   private static void labels(GuiGraphicsExtractor g, Minecraft mc, Config.Profile p, DeltaTracker delta) {
      float pt = delta.getGameTimeDeltaPartialTick(false);
      LocalPlayer me = mc.player;
      Vec3 eye = me.getEyePosition(pt);

      for (Player o : Combat.visible) {
         if (!o.isRemoved() && (p.show != Config.Show.TARGET || o == Combat.target) && (p.show != Config.Show.DAMAGED || !(o.getHealth() >= o.getMaxHealth()))) {
            Vec3 d = o.getPosition(pt).add(0.0, o.getBbHeight() + 0.8, 0.0).subtract(eye);
            float[] s = Project.toScreen(
               d.x, d.y, d.z, me.getViewYRot(pt), me.getViewXRot(pt), ((Integer)mc.options.fov().get()).intValue(), g.guiWidth(), g.guiHeight()
            );
            if (s != null) {
               int x = (int)s[0];
               int y = (int)s[1];
               float frac = Math.clamp(o.getHealth() / Math.max(1.0F, o.getMaxHealth()), 0.0F, 1.0F);
               int color = 0xFF000000 | (frac > 0.6F ? p.hpHigh : (frac > 0.3F ? p.hpMid : p.hpLow));
               String text = hp(o) + String.format(Locale.ROOT, " | %.0fm | A%d", me.distanceTo(o), o.getArmorValue());
               g.centeredText(mc.font, text, x, y - 12, color);
               g.fill(x - 21, y - 2, x + 21, y + 3, -1073741824);
               g.fill(x - 20, y - 1, x - 20 + (int)(40.0F * frac), y + 2, color);
            }
         }
      }
   }

   private static void highlight(GuiGraphicsExtractor g, Minecraft mc, DeltaTracker delta) {
      float pt = delta.getGameTimeDeltaPartialTick(false);
      LocalPlayer me = mc.player;
      Vec3 eye = me.getEyePosition(pt);
      int fov = ((Integer)mc.options.fov().get()).intValue();

      // Combat.visible holds only players in line of sight, so nothing shows through walls.
      for (Player o : Combat.visible) {
         if (o.isRemoved()) {
            continue;
         }

         Vec3 d = o.getPosition(pt).subtract(eye);
         float[] feet = Project.toScreen(d.x, d.y, d.z, me.getViewYRot(pt), me.getViewXRot(pt), fov, g.guiWidth(), g.guiHeight());
         float[] head = Project.toScreen(d.x, d.y + o.getBbHeight() + 0.1, d.z, me.getViewYRot(pt), me.getViewXRot(pt), fov, g.guiWidth(), g.guiHeight());
         if (feet != null && head != null) {
            int h = (int)Math.abs(feet[1] - head[1]);
            int w = Math.max(4, h / 2);
            int x = (int)((feet[0] + head[0]) / 2.0F) - w / 2;
            int y = (int)Math.min(feet[1], head[1]);
            Extras.aura(g, x, y, w, h, o.getId() * 97);
         }
      }
   }

   private static void feedback(GuiGraphicsExtractor g, Minecraft mc, Config.Profile p) {
      int cx = g.guiWidth() / 2;
      int cy = g.guiHeight() / 2;
      long now = System.currentTimeMillis();
      long age = now - Combat.lastHit;
      if (p.hitMarker && age < 250L) {
         int off = 4 + (int)(age / 60L);
         int col = 0xFF000000 | p.hitColor;

         for (int i = 0; i < 4; i++) {
            int a = off + i;

            for (int sx : new int[]{-1, 1}) {
               for (int sy : new int[]{-1, 1}) {
                  g.fill(cx + sx * a, cy + sy * a, cx + sx * a + 1, cy + sy * a + 1, col);
               }
            }
         }
      }

      if (p.critNotice && now < Combat.critUntil) {
         g.centeredText(mc.font, "CRIT!", cx, cy - 24, 0xFF000000 | p.hitColor);
      }
   }

   static void crosshair(GuiGraphicsExtractor g, Config.Profile p) {
      int x = g.guiWidth() / 2;
      int y = g.guiHeight() / 2;
      int c = 0xFF000000 | p.crossColor;
      switch (p.cross) {
         case DOT:
            g.fill(x - 1, y - 1, x + 1, y + 1, c);
            break;
         case PLUS:
            g.fill(x - 5, y, x + 6, y + 1, c);
            g.fill(x, y - 5, x + 1, y + 6, c);
            break;
         case CIRCLE:
            for (int a = 0; a < 360; a += 15) {
               int px = x + (int)Math.round(5.0 * Math.cos(Math.toRadians(a)));
               int py = y + (int)Math.round(5.0 * Math.sin(Math.toRadians(a)));
               g.fill(px, py, px + 1, py + 1, c);
            }
      }
   }
}
