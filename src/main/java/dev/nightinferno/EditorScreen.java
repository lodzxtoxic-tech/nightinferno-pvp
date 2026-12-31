package dev.nightinferno;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class EditorScreen extends Screen {
   private final Screen parent;
   private final Map<Config.Element, int[]> bounds = new EnumMap<>(Config.Element.class);
   private Config.Box dragging;
   private double grabX;
   private double grabY;

   EditorScreen(Screen parent) {
      super(Component.literal("HUD editor"));
      this.parent = parent;
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      super.extractRenderState(g, mouseX, mouseY, delta);
      Config.Profile p = Config.get().p();
      g.centeredText(this.font, "Drag to move, scroll to resize, Esc to save", this.width / 2, this.height / 2, -1);

      for (Config.Element e : Config.Element.values()) {
         Config.Box b = p.boxes.get(e);
         if (b.on) {
            this.bounds.put(e, Hud.box(g, this.minecraft, p, b, List.of(e.name())));
         }
      }
   }

   private Config.Box at(double x, double y) {
      for (Entry<Config.Element, int[]> e : this.bounds.entrySet()) {
         int[] r = e.getValue();
         if (x >= r[0] && x <= r[0] + r[2] && y >= r[1] && y <= r[1] + r[3]) {
            return Config.get().p().boxes.get(e.getKey());
         }
      }

      return null;
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      this.dragging = this.at(event.x(), event.y());
      if (this.dragging == null) {
         return super.mouseClicked(event, doubleClick);
      } else {
         this.grabX = event.x() - this.dragging.x * this.width;
         this.grabY = event.y() - this.dragging.y * this.height;
         return true;
      }
   }

   public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
      if (this.dragging == null) {
         return super.mouseDragged(event, dx, dy);
      } else {
         this.dragging.x = (float)Math.clamp((event.x() - this.grabX) / this.width, 0.0, 0.98);
         this.dragging.y = (float)Math.clamp((event.y() - this.grabY) / this.height, 0.0, 0.98);
         return true;
      }
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      this.dragging = null;
      return super.mouseReleased(event);
   }

   public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
      Config.Box b = this.at(x, y);
      if (b == null) {
         return super.mouseScrolled(x, y, scrollX, scrollY);
      } else {
         b.scale = (float)Math.clamp(b.scale + scrollY * 0.1, 0.5, 2.5);
         return true;
      }
   }

   public void onClose() {
      Config.get().save();
      this.minecraft.gui.setScreen(this.parent);
   }
}
