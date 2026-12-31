package dev.nightinferno;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

public final class Config {
   public Config.Mode mode = Config.Mode.SWORD;
   public boolean hud = true;
   public boolean minimal = false;
   public Map<Config.Mode, Config.Profile> profiles = new EnumMap<>(Config.Mode.class);
   public FpsProfiles.Saved original;
   public java.util.List<String> savedPacks;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static Config instance;

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("nightinferno.json");
   }

   public static Config get() {
      if (instance == null) {
         try {
            if (Files.exists(file())) {
               instance = (Config)GSON.fromJson(Files.readString(file()), Config.class);
            }
         } catch (RuntimeException | IOException var3) {
            System.err.println("[NightInferno] Bad config, keeping a .bak copy: " + var3);

            try {
               Files.copy(file(), file().resolveSibling("nightinferno.json.bak"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException var2) {
            }
         }

         if (instance == null) {
            instance = new Config();
         }

         if (instance.mode == null) {
            instance.mode = Config.Mode.SWORD;
         }
      }

      return instance;
   }

   public Config.Profile p() {
      Config.Profile p = this.profiles.computeIfAbsent(this.mode, m -> new Config.Profile());
      if (p.boxes.size() < Config.Element.values().length) {
         p.fill();
      }

      return p;
   }

   public void save() {
      try {
         Files.writeString(file(), GSON.toJson(this));
      } catch (IOException var2) {
         System.err.println("[NightInferno] Could not save config: " + var2);
      }
   }

   public static final class Box {
      public boolean on = true;
      public float x;
      public float y;
      public float scale = 1.0F;

      Box() {
      }

      Box(float x, float y) {
         this.x = x;
         this.y = y;
      }
   }

   public static enum Cross {
      VANILLA,
      DOT,
      PLUS,
      CIRCLE;
   }

   public static enum Element {
      FPS,
      PING,
      CPS,
      TARGET,
      ARMOR,
      EFFECTS,
      COORDS,
      COMBO,
      TOTEMS,
      MODE,
      KEYS,
      DIRECTION,
      KILLS,
      SESSION;
   }

   public static enum Fps {
      OFF,
      POTATO,
      LOW,
      BALANCED,
      HIGH,
      ULTRA;
   }

   public static enum Mode {
      SWORD,
      AXE,
      CRYSTAL,
      BEDWARS,
      UHC,
      PRACTICE,
      CUSTOM;
   }

   public static final class Profile {
      public Config.Fps fps = Config.Fps.OFF;
      public Config.Cross cross = Config.Cross.VANILLA;
      public int crossColor = 16777215;
      public int hitColor = 14423100;
      public int accent = 9125375;
      public int hpHigh = 5635925;
      public int hpMid = 16766208;
      public int hpLow = 16724787;
      public boolean hitMarker = true;
      public boolean particlesOff = false;
      public boolean highlight = false;
      public boolean aura = true;
      public boolean killSound = true;
      public boolean lowHp = true;
      public Config.Sound sound = Config.Sound.ARROW;
      public boolean hitSound = true;
      public boolean critNotice = true;
      public boolean nameHealth = true;
      public Config.Show show = Config.Show.ALL;
      public int range = 32;
      public Map<Config.Element, Config.Box> boxes = new EnumMap<>(Config.Element.class);

      void fill() {
         this.def(Config.Element.FPS, 0.01F, 0.01F);
         this.def(Config.Element.PING, 0.01F, 0.05F);
         this.def(Config.Element.CPS, 0.01F, 0.09F);
         this.def(Config.Element.COORDS, 0.01F, 0.13F);
         this.def(Config.Element.MODE, 0.01F, 0.17F);
         this.def(Config.Element.TOTEMS, 0.01F, 0.21F);
         this.def(Config.Element.TARGET, 0.55F, 0.55F);
         this.def(Config.Element.COMBO, 0.44F, 0.62F);
         this.def(Config.Element.ARMOR, 0.8F, 0.7F);
         this.def(Config.Element.EFFECTS, 0.8F, 0.3F);
         this.def(Config.Element.KEYS, 0.01F, 0.65F);
         this.def(Config.Element.DIRECTION, 0.47F, 0.01F);
         this.def(Config.Element.KILLS, 0.01F, 0.25F);
         this.def(Config.Element.SESSION, 0.01F, 0.29F);
         if (this.sound == null) {
            this.sound = Config.Sound.ARROW;
         }
         if (this.fps == null) {
            this.fps = Config.Fps.OFF;
         }

         if (this.cross == null) {
            this.cross = Config.Cross.VANILLA;
         }

         if (this.show == null) {
            this.show = Config.Show.ALL;
         }

         this.range = Math.clamp((long)this.range, 4, 64);
      }

      private void def(Config.Element e, float x, float y) {
         this.boxes.putIfAbsent(e, new Config.Box(x, y));
      }
   }

   public static enum Sound {
      ARROW,
      ORB,
      PLING,
      CHIME,
      ANVIL;
   }

   public static enum Show {
      ALL,
      DAMAGED,
      TARGET;
   }
}
