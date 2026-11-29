package nekopaint.core;

/** Finds a connected region of similar pixels (for the bucket tool and the magic wand). */
public final class FloodFill {
    private FloodFill() {
    }

    /**
     * Marks the pixels connected to the start point whose colour is close to the start colour.
     *
     * @param px premultiplied ARGB pixels, row by row
     * @param tolerance 0..255; the largest allowed difference in any channel
     * @return one byte per pixel, 1 inside the region
     */
    public static byte[] region(int[] px, int w, int h, int sx, int sy, int tolerance) {
        byte[] mask = new byte[w * h];
        if (sx < 0 || sy < 0 || sx >= w || sy >= h) {
            return mask;
        }
        int target = px[sy * w + sx];
        int[] stack = new int[256];
        int sp = 0;
        stack[sp++] = sy * w + sx;
        mask[sy * w + sx] = 1;
        while (sp > 0) {
            int p = stack[--sp];
            int x = p % w;
            int y = p / w;
            for (int d = 0; d < 4; d++) {
                int nx = d == 0 ? x - 1 : d == 1 ? x + 1 : x;
                int ny = d == 2 ? y - 1 : d == 3 ? y + 1 : y;
                if (nx < 0 || ny < 0 || nx >= w || ny >= h) {
                    continue;
                }
                int q = ny * w + nx;
                if (mask[q] != 0 || !close(px[q], target, tolerance)) {
                    continue;
                }
                mask[q] = 1;
                if (sp == stack.length) {
                    stack = java.util.Arrays.copyOf(stack, sp * 2);
                }
                stack[sp++] = q;
            }
        }
        return mask;
    }

    /** Grows the region by the given number of pixels (to cover soft edges of line art). */
    public static byte[] grow(byte[] mask, int w, int h, int pixels) {
        byte[] cur = mask;
        for (int i = 0; i < pixels; i++) {
            byte[] next = cur.clone();
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int p = y * w + x;
                    if (cur[p] != 0) {
                        continue;
                    }
                    if ((x > 0 && cur[p - 1] != 0) || (x < w - 1 && cur[p + 1] != 0)
                            || (y > 0 && cur[p - w] != 0) || (y < h - 1 && cur[p + w] != 0)) {
                        next[p] = 1;
                    }
                }
            }
            cur = next;
        }
        return cur;
    }

    private static boolean close(int a, int b, int tol) {
        return Math.abs((a >>> 24) - (b >>> 24)) <= tol
                && Math.abs(((a >> 16) & 255) - ((b >> 16) & 255)) <= tol
                && Math.abs(((a >> 8) & 255) - ((b >> 8) & 255)) <= tol
                && Math.abs((a & 255) - (b & 255)) <= tol;
    }
}
