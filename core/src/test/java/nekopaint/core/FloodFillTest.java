package nekopaint.core;

import static org.junit.Assert.*;

import org.junit.Test;

public class FloodFillTest {
    @Test
    public void fillsOnlyConnectedArea() {
        int w = 6, h = 3;
        int[] px = new int[w * h];
        for (int y = 0; y < h; y++) {
            px[y * w + 3] = 0xFF000000;   // black wall at x = 3
        }
        byte[] m = FloodFill.region(px, w, h, 0, 1, 0);
        assertEquals(1, m[0]);
        assertEquals(1, m[1 * w + 2]);
        assertEquals(0, m[3]);
        assertEquals(0, m[5]);
    }

    @Test
    public void toleranceMergesSimilarColours() {
        int[] px = {0xFF101010, 0xFF181818, 0xFFFFFFFF};
        assertEquals(0, FloodFill.region(px, 3, 1, 0, 0, 4)[1]);
        assertEquals(1, FloodFill.region(px, 3, 1, 0, 0, 10)[1]);
        assertEquals(0, FloodFill.region(px, 3, 1, 0, 0, 10)[2]);
    }

    @Test
    public void growAddsAPixelRing() {
        int[] px = new int[9];
        for (int i = 0; i < 9; i++) {
            px[i] = i == 4 ? 0xFF000000 : 0xFFFFFFFF;
        }
        FloodFill.Region r = FloodFill.fill(px, 3, 3, 1, 1, 0);
        FloodFill.grow(r, 3, 3, 1);
        byte[] g = r.mask;
        assertEquals(0, r.minX - 0 == 0 ? 0 : 1);
        assertEquals(1, g[1]);
        assertEquals(1, g[3]);
        assertEquals(0, g[0]);
    }

    @Test
    public void bigEmptyCanvasIsFast() {
        int w = 4000, h = 4000;
        int[] px = new int[w * h];
        long t = System.nanoTime();
        FloodFill.Region r = FloodFill.fill(px, w, h, 10, 10, 0);
        long ms = (System.nanoTime() - t) / 1000000;
        assertEquals(w * h, r.count);
        assertTrue("took " + ms + " ms", ms < 3000);
    }

    @Test
    public void editorBucketFillIsUndoable() {
        Document d = new Document(4, 1);
        d.addLayer("a");
        Editor e = new Editor(d, 20);
        assertTrue(e.bucketFill(0, 0, 0, 0xFF0000, 0, 0, false));
        assertEquals(0xFFFF0000, d.getLayer(0).getPixel(3, 0));
        assertTrue(e.undo());
        assertEquals(0, d.getLayer(0).getPixel(3, 0));
    }
}
