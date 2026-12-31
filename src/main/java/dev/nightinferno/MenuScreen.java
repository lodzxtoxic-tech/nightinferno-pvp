package dev.nightinferno;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

public final class MenuScreen extends Screen {
   private static final int[] COLORS = {0x4F8CFF, 0x8B3DFF, 0x00E5FF, 0x55FF55, 0xFFD500, 0xFF3D6E, 0xFFFFFF};
   private static final String[] TABS = {"Combat", "Visuals", "Sound", "HUD", "Settings"};
   private static int tab;
   private final List<Card> cards = new ArrayList<>();
   private final float[] anim = new float[32];
   private long opened = System.currentTimeMillis();
   private int px, py, pw, ph, scroll;

   private record Card(String name, Supplier<String> value, BooleanSupplier on, Runnable click) {
   }

   MenuScreen() {
      super(Component.literal("NIGHT INFERNO"));
   }

   protected void init() {
      pw = Math.min(380, width - 16);
      ph = Math.min(230, height - 16);
      px = (width - pw) / 2;
      py = (height - ph) / 2;
      build();
   }

   private void toggle(String name, BooleanSupplier on, Runnable click) {
      cards.add(new Card(name, () -> on.getAsBoolean() ? "ON" : "OFF", on, click));
   }

   private void cycle(String name, Supplier<String> value, Runnable click) {
      cards.add(new Card(name, value, null, click));
   }

   private void build() {
      cards.clear();
      scroll = 0;
      Config c = Config.get();
      Config.Profile p = c.p();
      if (tab == 0) {
         cycle("Mode", () -> c.mode.name(), () -> {
            c.mode = next(c.mode);
            FpsProfiles.apply(c.p().fps);
            build();
         });
         toggle("Hit marker", () -> p.hitMarker, () -> p.hitMarker = !p.hitMarker);
         toggle("Crit notice", () -> p.critNotice, () -> p.critNotice = !p.critNotice);
         toggle("Head health", () -> p.nameHealth, () -> p.nameHealth = !p.nameHealth);
         cycle("Show for", () -> p.show.name(), () -> p.show = next(p.show));
         cycle("Range", () -> "" + p.range, () -> p.range = p.range >= 64 ? 8 : p.range + 8);
         toggle("Low HP warning", () -> p.lowHp, () -> p.lowHp = !p.lowHp);
      } else if (tab == 1) {
         toggle("Player highlight", () -> p.highlight, () -> p.highlight = !p.highlight);
         toggle("RGB aura", () -> p.aura, () -> p.aura = !p.aura);
         toggle("Low fire", () -> Extras.packOn(Extras.LOW_FIRE), () -> Extras.togglePack(Extras.LOW_FIRE));
         toggle("Small shield", () -> Extras.packOn(Extras.SMALL_SHIELD), () -> Extras.togglePack(Extras.SMALL_SHIELD));
         toggle("Particles off", () -> p.particlesOff, () -> p.particlesOff = !p.particlesOff);
         toggle("Tiny tools", () -> Extras.packOn(Extras.TINY_TOOLS), () -> Extras.togglePack(Extras.TINY_TOOLS));
         toggle("Black & white", () -> Extras.packOn(Extras.BLACK_WHITE), () -> Extras.togglePack(Extras.BLACK_WHITE));
         toggle("My resource packs", () -> c.savedPacks == null, Extras::toggleUserPacks);
      } else if (tab == 2) {
         toggle("Hit sound", () -> p.hitSound, () -> p.hitSound = !p.hitSound);
         cycle("Sound type", () -> p.sound.name(), () -> {
            p.sound = next(p.sound);
            if (minecraft.player != null) {
               Extras.play(minecraft.player, p.sound, 1.0F);
            }
         });
         toggle("Kill sound", () -> p.killSound, () -> p.killSound = !p.killSound);
      } else if (tab == 3) {
         for (Config.Element e : Config.Element.values()) {
            Config.Box b = p.boxes.get(e);
            toggle(e.name(), () -> b.on, () -> b.on = !b.on);
         }
         cycle("Edit layout", () -> "OPEN", () -> minecraft.gui.setScreen(new EditorScreen(this)));
      } else {
         cycle("FPS profile", () -> p.fps.name(), () -> {
            p.fps = next(p.fps);
            FpsProfiles.apply(p.fps);
         });
         cycle("Crosshair", () -> p.cross.name(), () -> p.cross = next(p.cross));
         cycle("Crosshair color", () -> hex(p.crossColor), () -> p.crossColor = color(p.crossColor));
         cycle("Hit color", () -> hex(p.hitColor), () -> p.hitColor = color(p.hitColor));
         cycle("Theme color", () -> hex(p.accent), () -> p.accent = color(p.accent));
         cycle("Reset mode", () -> "CLICK", () -> {
            c.profiles.remove(c.mode);
            FpsProfiles.apply(c.p().fps);
            build();
         });
      }
   }

   private int[] rect(int i) {
      int w = (pw - 100) / 2;
      return new int[]{px + 88 + i % 2 * (w + 6), py + 34 + (i / 2 - scroll) * 30, w, 26};
   }

   private int rows() {
      return (ph - 40) / 30;
   }

   private static boolean inside(double mx, double my, int x, int y, int w, int h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   private static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
      g.fill(x + 2, y, x + w - 2, y + h, color);
      g.fill(x, y + 2, x + 2, y + h - 2, color);
      g.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      int accent = Config.get().p().accent;
      float t = Math.min(1.0F, (System.currentTimeMillis() - opened) / 250.0F);
      float ease = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
      g.pose().pushMatrix();
      g.pose().translate(0.0F, (1.0F - ease) * 40.0F);
      Extras.aura(g, px, py, pw, ph, 0);
      round(g, px, py, pw, ph, 0xF20B0D13);
      // soft blue light in the lower corner
      for (int i = 0; i < 24; i++) {
         g.fill(px + 2, py + ph - 2 - i * 3, px + 2 + pw / 2 - i * 6, py + ph + 1 - i * 3, (24 - i) << 24 | accent);
      }
      g.centeredText(font, "NIGHT INFERNO", px + pw / 2, py + 8, 0xFF000000 | Extras.rgb(0));
      g.centeredText(font, "PvP Client", px + pw / 2, py + 19, 0xFF7C8499);

      for (int i = 0; i < TABS.length; i++) {
         int y = py + 34 + i * 24;
         boolean hover = inside(mouseX, mouseY, px + 8, y, 72, 20);
         round(g, px + 8, y, 72, 20, i == tab ? 0xFF000000 | accent : (hover ? 0xFF232838 : 0xFF141824));
         g.centeredText(font, TABS[i], px + 44, y + 6, -1);
      }

      for (int i = 0; i < cards.size(); i++) {
         int[] r = rect(i);
         int row = i / 2 - scroll;
         if (row < 0 || row >= rows()) {
            continue;
         }

         Card card = cards.get(i);
         boolean hover = inside(mouseX, mouseY, r[0], r[1], r[2], r[3]);
         if (hover) {
            round(g, r[0] - 1, r[1] - 1, r[2] + 2, r[3] + 2, 0xFF000000 | accent);
         }
         round(g, r[0], r[1], r[2], r[3], hover ? 0xFF1D2233 : 0xFF151926);
         g.text(font, card.name(), r[0] + 6, r[1] + 4, -1, true);
         if (card.on() == null) {
            g.text(font, card.value().get(), r[0] + 6, r[1] + 15, 0xFF000000 | accent, true);
         } else {
            boolean on = card.on().getAsBoolean();
            anim[i % anim.length] += ((on ? 1.0F : 0.0F) - anim[i % anim.length]) * Math.min(1.0F, delta * 0.5F);
            g.text(font, card.value().get(), r[0] + 6, r[1] + 15, 0xFF7C8499, false);
            int sx = r[0] + r[2] - 28;
            round(g, sx, r[1] + 8, 22, 10, on ? 0xFF000000 | accent : 0xFF353B4D);
            round(g, sx + 1 + (int)(anim[i % anim.length] * 12.0F), r[1] + 9, 8, 8, -1);
         }
      }

      if (cards.size() > rows() * 2) {
         g.centeredText(font, "scroll for more", px + pw / 2 + 40, py + ph - 9, 0xFF7C8499);
      }
      g.pose().popMatrix();
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      double mx = event.x(), my = event.y();
      for (int i = 0; i < TABS.length; i++) {
         if (inside(mx, my, px + 8, py + 34 + i * 24, 72, 20)) {
            tab = i;
            build();
            click();
            return true;
         }
      }

      for (int i = 0; i < cards.size(); i++) {
         int[] r = rect(i);
         int row = i / 2 - scroll;
         if (row >= 0 && row < rows() && inside(mx, my, r[0], r[1], r[2], r[3])) {
            Config c = Config.get();
            cards.get(i).click().run();
            c.save();
            click();
            return true;
         }
      }

      return super.mouseClicked(event, doubleClick);
   }

   public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
      int max = Math.max(0, (cards.size() + 1) / 2 - rows());
      scroll = Math.clamp((long)(scroll - (int)Math.signum(scrollY)), 0, max);
      return true;
   }

   private void click() {
      if (minecraft.player != null) {
         minecraft.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.3F, 1.2F);
      }
   }

   private static <E extends Enum<E>> E next(E e) {
      E[] all = e.getDeclaringClass().getEnumConstants();
      return all[(e.ordinal() + 1) % all.length];
   }

   private static int color(int now) {
      for (int i = 0; i < COLORS.length; i++) {
         if (COLORS[i] == now) {
            return COLORS[(i + 1) % COLORS.length];
         }
      }
      return COLORS[0];
   }

   private static String hex(int c) {
      return String.format("#%06X", c);
   }
}
