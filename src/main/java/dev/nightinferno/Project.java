package dev.nightinferno;

public final class Project {
   public static float[] toScreen(double dx, double dy, double dz, float yaw, float pitch, double fov, int w, int h) {
      double ya = Math.toRadians(yaw);
      double pa = Math.toRadians(pitch);
      double fx = -Math.sin(ya) * Math.cos(pa);
      double fy = -Math.sin(pa);
      double fz = Math.cos(ya) * Math.cos(pa);
      double rx = -Math.cos(ya);
      double rz = -Math.sin(ya);
      double ux = -rz * fy;
      double uy = rz * fx - rx * fz;
      double uz = rx * fy;
      double depth = dx * fx + dy * fy + dz * fz;
      if (depth < 0.1) {
         return null;
      } else {
         double k = h / 2.0 / Math.tan(Math.toRadians(fov) / 2.0) / depth;
         return new float[]{(float)(w / 2.0 + (dx * rx + dz * rz) * k), (float)(h / 2.0 - (dx * ux + dy * uy + dz * uz) * k)};
      }
   }
}
