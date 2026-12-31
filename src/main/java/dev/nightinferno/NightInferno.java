package dev.nightinferno;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;

public final class NightInferno implements ClientModInitializer {
   private static Category category;

   public void onInitializeClient() {
      Extras.registerPacks();
      category = Category.register(Identifier.fromNamespaceAndPath("nightinferno", "main"));
      KeyMapping menu = key("menu", 229);
      KeyMapping fps = key("fps", 63);
      KeyMapping target = key("target", 64);
      KeyMapping hud = key("hud", 65);
      KeyMapping keys = key("keys", 66);
      KeyMapping minimal = key("minimal", 67);
      KeyMapping zoom = key("zoom", 6);
      KeyMapping glow = key("highlight", 10);
      HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("nightinferno", "hud"), Hud::render);
      HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (g, delta) -> {
         Config c = Config.get();
         if (c.hud && c.p().cross != Config.Cross.VANILLA && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            Hud.crosshair(g, c.p());
         } else {
            vanilla.extractRenderState(g, delta);
         }
      });
      AttackEntityCallback.EVENT.register((AttackEntityCallback)(player, level, hand, entity, hit) -> {
         Minecraft mc = Minecraft.getInstance();
         if (level.isClientSide() && player == mc.player && entity instanceof LivingEntity living) {
            Combat.attacked(mc.player, living);
         }

         return InteractionResult.PASS;
      });
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(listener, mc) -> Combat.reset());
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)mc -> {
         Combat.tick(mc);
         Config c = Config.get();

         Extras.zoom(mc, zoom.isDown());

         while (glow.consumeClick()) {
            c.p().highlight = !c.p().highlight;
            say(mc, "Player highlight: " + (c.p().highlight ? "ON" : "OFF"));
            c.save();
         }

         while (menu.consumeClick()) {
            mc.gui.setScreen(new MenuScreen());
         }

         while (fps.consumeClick()) {
            Config.Fps[] all = Config.Fps.values();
            c.p().fps = all[(c.p().fps.ordinal() + 1) % all.length];
            FpsProfiles.apply(c.p().fps);
            say(mc, "FPS profile: " + c.p().fps);
            c.save();
         }

         while (target.consumeClick()) {
            toggle(c, Config.Element.TARGET);
         }

         while (keys.consumeClick()) {
            toggle(c, Config.Element.KEYS);
         }

         while (hud.consumeClick()) {
            c.hud = !c.hud;
            c.save();
         }

         while (minimal.consumeClick()) {
            c.minimal = !c.minimal;
            c.save();
         }
      });
   }

   private static KeyMapping key(String name, int code) {
      return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.nightinferno." + name, code, category));
   }

   private static void toggle(Config c, Config.Element e) {
      Config.Box b = c.p().boxes.get(e);
      b.on = !b.on;
      c.save();
   }

   private static void say(Minecraft mc, String text) {
      if (mc.player != null) {
         mc.player.sendOverlayMessage(Component.literal(text));
      }
   }
}
