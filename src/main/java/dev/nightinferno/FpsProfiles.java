package dev.nightinferno;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.server.level.ParticleStatus;

public final class FpsProfiles {
   public static void apply(Config.Fps fps) {
      Options o = Minecraft.getInstance().options;
      Config c = Config.get();
      if (fps == Config.Fps.OFF) {
         FpsProfiles.Saved s = c.original;
         if (s == null) {
            return;
         }

         set(o, s.render, s.simulation, s.entities, s.shadows, s.particles, s.clouds);
         c.original = null;
      } else {
         if (c.original == null) {
            FpsProfiles.Saved s = new FpsProfiles.Saved();
            s.render = (Integer)o.renderDistance().get();
            s.simulation = (Integer)o.simulationDistance().get();
            s.entities = (Double)o.entityDistanceScaling().get();
            s.shadows = (Boolean)o.entityShadows().get();
            s.particles = (ParticleStatus)o.particles().get();
            s.clouds = (CloudStatus)o.cloudStatus().get();
            c.original = s;
         }

         switch (fps) {
            case POTATO:
               set(o, 4, 5, 0.5, false, ParticleStatus.MINIMAL, CloudStatus.OFF);
               break;
            case LOW:
               set(o, 6, 5, 0.75, false, ParticleStatus.MINIMAL, CloudStatus.OFF);
               break;
            case BALANCED:
               set(o, 8, 6, 1.0, false, ParticleStatus.DECREASED, CloudStatus.FAST);
               break;
            case HIGH:
               set(o, 12, 8, 1.0, true, ParticleStatus.DECREASED, CloudStatus.FAST);
               break;
            default:
               set(o, 16, 10, 1.25, true, ParticleStatus.ALL, CloudStatus.FANCY);
         }
      }

      o.save();
   }

   private static void set(Options o, int render, int sim, double ent, boolean shadows, ParticleStatus p, CloudStatus cl) {
      o.renderDistance().set(render);
      o.simulationDistance().set(sim);
      o.entityDistanceScaling().set(ent);
      o.entityShadows().set(shadows);
      o.particles().set(p);
      o.cloudStatus().set(cl);
   }

   public static final class Saved {
      int render;
      int simulation;
      double entities;
      boolean shadows;
      ParticleStatus particles;
      CloudStatus clouds;
   }
}
