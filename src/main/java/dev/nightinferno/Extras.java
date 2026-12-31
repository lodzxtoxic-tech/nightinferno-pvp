package dev.nightinferno;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

final class Extras {
   static final long START = System.currentTimeMillis();
   static final String LOW_FIRE = "nightinferno:low_fire";
   static final String SMALL_SHIELD = "nightinferno:small_shield";
   static final String TINY_TOOLS = "nightinferno:tiny_tools";
   static final String BLACK_WHITE = "nightinferno:black_white";
   private static Integer fovBefore;

   static void registerPacks() {
      FabricLoader.getInstance().getModContainer("nightinferno").ifPresent(mod -> {
         for (String id : new String[]{LOW_FIRE, SMALL_SHIELD, TINY_TOOLS, BLACK_WHITE}) {
            Identifier key = Identifier.parse(id);
            ResourceLoader.registerBuiltinPack(key, mod, Component.literal("NIGHT INFERNO " + key.getPath()), PackActivationType.NORMAL);
         }
      });
   }

   static boolean packOn(String id) {
      return Minecraft.getInstance().getResourcePackRepository().getSelectedIds().contains(id);
   }

   static void togglePack(String id) {
      PackRepository repo = Minecraft.getInstance().getResourcePackRepository();
      List<String> ids = new ArrayList<>(repo.getSelectedIds());
      if (!ids.remove(id)) {
         ids.add(id);
      }

      apply(repo, ids);
   }

   /** Turns all of the player's own resource packs off, or back on. */
   static void toggleUserPacks() {
      Config c = Config.get();
      PackRepository repo = Minecraft.getInstance().getResourcePackRepository();
      List<String> ids = new ArrayList<>(repo.getSelectedIds());
      if (c.savedPacks == null) {
         List<String> mine = ids.stream().filter(s -> s.startsWith("file/")).toList();
         if (mine.isEmpty()) {
            return;
         }

         c.savedPacks = new ArrayList<>(mine);
         ids.removeAll(mine);
      } else {
         ids.addAll(c.savedPacks);
         c.savedPacks = null;
      }

      c.save();
      apply(repo, ids);
   }

   private static void apply(PackRepository repo, List<String> ids) {
      repo.setSelected(ids);
      Minecraft.getInstance().options.updateResourcePacks(repo);
   }

   static void play(LocalPlayer me, Config.Sound sound, float pitch) {
      SoundEvent e = switch (sound) {
         case ARROW -> SoundEvents.ARROW_HIT_PLAYER;
         case ORB -> SoundEvents.EXPERIENCE_ORB_PICKUP;
         case PLING -> SoundEvents.NOTE_BLOCK_PLING.value();
         case CHIME -> SoundEvents.AMETHYST_BLOCK_CHIME;
         case ANVIL -> SoundEvents.ANVIL_LAND;
      };
      me.playSound(e, 0.5F, pitch);
   }

   static void zoom(Minecraft mc, boolean down) {
      if (down && fovBefore == null) {
         fovBefore = mc.options.fov().get();
         mc.options.fov().set(30);
      } else if (!down && fovBefore != null) {
         mc.options.fov().set(fovBefore);
         fovBefore = null;
      }
   }

   static int rgb(long offset) {
      float hue = ((System.currentTimeMillis() + offset) % 3000L) / 3000.0F;
      return java.awt.Color.HSBtoRGB(hue, 0.8F, 1.0F) & 0xFFFFFF;
   }

   /** Flowing RGB border with a soft glow around it. */
   static void aura(GuiGraphicsExtractor g, int x, int y, int w, int h, int seed) {
      for (int layer = 2; layer >= 0; layer--) {
         int alpha = layer == 0 ? 0xFF : (layer == 1 ? 0x60 : 0x28);
         int x0 = x - layer;
         int y0 = y - layer;
         int x1 = x + w + layer;
         int y1 = y + h + layer;
         for (int i = x0; i < x1; i += 6) {
            int end = Math.min(i + 6, x1);
            g.fill(i, y0, end, y0 + 1, alpha << 24 | rgb(seed + i * 12L));
            g.fill(i, y1 - 1, end, y1, alpha << 24 | rgb(seed + 1500 + i * 12L));
         }
         for (int j = y0 + 1; j < y1 - 1; j += 6) {
            int end = Math.min(j + 6, y1 - 1);
            g.fill(x0, j, x0 + 1, end, alpha << 24 | rgb(seed + 2200 + j * 12L));
            g.fill(x1 - 1, j, x1, end, alpha << 24 | rgb(seed + 700 + j * 12L));
         }
      }
   }
}
