package nekopaint.core;

/** Finds a connected region of similar pixels (for the bucket tool and the magic wand). */
public final class FloodFill {
    private FloodFill() {
    }

    /** The result: a mask plus the box around the marked pixels. */
    public static final class Region {
        public final byte[] mask;
        public int minX = Integer.MAX_VALUE;
        public int minY = Integer.MAX_VALUE;
        public int maxX = -1;
        public int maxY = -1;
        public int count;

        Region(int size) {
            mask = new byte[size];
        }

        public boolean isEmpty() {
            return count == 0;
        }

        void add(int x, int y) {
            if (x < minX) {
                minX = x;
            }
            if (x > maxX) {
                maxX = x;
            }
            if (y < minY) {
                minY = y;
            }
            if (y > maxY) {
                maxY = y;
            }
        }
    }

    /** Same as {@link #fill} but returns only the mask (one byte per pixel, 1 inside). */
    public static byte[] region(int[] px, int w, int h, int sx, int sy, int tolerance) {
        return fill(px, w, h, sx, sy, tolerance).mask;
    }

    /**
     * Marks the pixels connected to the start point whose colour is close to the start colour.
     * Works on whole runs of pixels at a time, so a big empty canvas takes a few milliseconds.
     *
     * @param px premultiplied ARGB pixels, row by row
     * @param tolerance 0..255; the largest allowed difference in any channel
     */
    public static Region fill(int[] px, int w, int h, int sx, int sy, int tolerance) {
        Region r = new Region(w * h);
        if (sx < 0 || sy < 0 || sx >= w || sy >= h) {
            return r;
        }
        byte[] mask = r.mask;
        int target = px[sy * w + sx];
        int[] stack = new int[256];
        int sp = 0;
        stack[sp++] = sx;
        stack[sp++] = sy;
        while (sp > 0) {
            int y = stack[--sp];
            int x = stack[--sp];
            int row = y * w;
            if (mask[row + x] != 0) {
                continue;
            }
            int lx = x;
            while (lx > 0 && mask[row + lx - 1] == 0 && close(px[row + lx - 1], target, tolerance)) {
                lx--;
            }
            int rx = x;
            while (rx < w - 1 && mask[row + rx + 1] == 0 && close(px[row + rx + 1], target, tolerance)) {
                rx++;
            }
            for (int i = lx; i <= rx; i++) {
                mask[row + i] = 1;
            }
            r.count += rx - lx + 1;
            r.add(lx, y);
            r.add(rx, y);
            for (int dy = -1; dy <= 1; dy += 2) {
                int ny = y + dy;
                if (ny < 0 || ny >= h) {
                    continue;
                }
                int nrow = ny * w;
                boolean inRun = false;
                for (int i = lx; i <= rx; i++) {
                    boolean ok = mask[nrow + i] == 0 && close(px[nrow + i], target, tolerance);
                    if (ok && !inRun) {
                        if (sp + 2 > stack.length) {
                            stack = java.util.Arrays.copyOf(stack, stack.length * 2);
                        }
                        stack[sp++] = i;
                        stack[sp++] = ny;
                    }
                    inRun = ok;
                }
            }
        }
        return r;
    }

    /** Grows the region by the given number of pixels (to cover soft edges of line art). */
    public static void grow(Region r, int w, int h, int pixels) {
        for (int n = 0; n < pixels && r.count > 0; n++) {
            int x0 = Math.max(0, r.minX - 1);
            int x1 = Math.min(w - 1, r.maxX + 1);
            int y0 = Math.max(0, r.minY - 1);
            int y1 = Math.min(h - 1, r.maxY + 1);
            byte[] m = r.mask;
            int[] add = new int[1024];
            int na = 0;
            for (int y = y0; y <= y1; y++) {
                for (int x = x0; x <= x1; x++) {
                    int p = y * w + x;
                    if (m[p] != 0) {
                        continue;
                    }
                    if ((x > 0 && m[p - 1] == 1) || (x < w - 1 && m[p + 1] == 1)
                            || (y > 0 && m[p - w] == 1) || (y < h - 1 && m[p + w] == 1)) {
                        if (na == add.length) {
                            add = java.util.Arrays.copyOf(add, na * 2);
                        }
                        add[na++] = p;
                    }
                }
            }
            for (int i = 0; i < na; i++) {
                int p = add[i];
                m[p] = 1;
                r.add(p % w, p / w);
            }
            r.count += na;
        }
    }

    private static boolean close(int a, int b, int tol) {
        return Math.abs((a >>> 24) - (b >>> 24)) <= tol
                && Math.abs(((a >> 16) & 255) - ((b >> 16) & 255)) <= tol
                && Math.abs(((a >> 8) & 255) - ((b >> 8) & 255)) <= tol
                && Math.abs((a & 255) - (b & 255)) <= tol;
    }
}
