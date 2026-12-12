package com.anotherstar.lolipickaxe;

/** Rules independent of Minecraft registries, also used by the offline checks. */
final class PortRules {
    static final int STACK_LIMIT = 2_000_000_000;

    static boolean mayModerate(boolean operator, boolean published, boolean self, boolean host, boolean protectedPlayer) {
        return operator && published && !self && !host && !protectedPlayer;
    }

    static boolean validImage(int width, int height) {
        return width > 0 && height > 0 && width <= 4096 && height <= 4096 && (long)width * height <= 8388608;
    }

    static float voidDamage(float original, float remaining, float absorption) {
        // Respect reductions from other mods. Avoid infinity minus infinity at absorption.
        return remaining > 0 && remaining == original && Float.isFinite(absorption)
            ? Float.POSITIVE_INFINITY : remaining;
    }

    static int nextRadius(int current, int max) {
        return (Math.clamp(current, 0, max) + 1) % (max + 1);
    }

    static int nextPage(int page, int direction, int count) {
        return Math.floorMod(page + Integer.signum(direction), count);
    }

    static boolean canInstall(int current, int offered, int maximum) {
        return current >= 0 && current < maximum && offered == current + 1;
    }

    static int accepted(int incoming, int visible, int reserve, int limit) {
        return Math.clamp((long) limit - visible - reserve, 0, incoming);
    }

    static int refill(int visible, int reserve, int maxVisible) {
        return Math.clamp(maxVisible - visible, 0, reserve);
    }

    static int replaceHalf(int old, int half, int shift) {
        return (old & ~(65535 << shift)) | ((half & 65535) << shift);
    }
}
