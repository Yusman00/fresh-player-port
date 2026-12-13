package local.freshplayer.smoke;
import local.freshplayer.FreshPlayerPort;
import net.minecraft.client.Minecraft;
import java.util.Arrays;

final class FrameProbe {
    private final long[] samples = new long[100000];
    private long start, last;
    private int block, n;
    private boolean enabled, vsync, original;
    private int limit;
    void frame() {
        if (block>=8) return;
        var mc = Minecraft.getInstance();
        var o = mc.options;
        long now = System.nanoTime();
        if (start == 0) {
            original = FreshPlayerPort.ENABLED.get();
            vsync = o.enableVsync().get(); limit = o.framerateLimit().get();
            o.enableVsync().set(false); o.framerateLimit().set(260);
            System.out.println("BENCH resolution="+mc.getWindow().getWidth()+"x"+mc.getWindow().getHeight());
            begin(); return;
        }
        if (now-start < 1_000_000_000L) return;
        if (last != 0) samples[n++] = now-last;
        last = now;
        if (now-start < 4_000_000_000L || n==0) return;
        if (FreshPlayerPort.ENABLED.get()!=enabled) throw new AssertionError("toggle");
        Arrays.sort(samples,0,n);
        long sum=0;
        for(int i=0;i<n;i++) sum+=samples[i];
        System.out.printf(java.util.Locale.ROOT,"BENCH block=%d enabled=%b frames=%d fps=%.2f p99ms=%.3f%n",block,enabled,n,n*1e9/sum,samples[(int)(n*.99)]/1e6);
        if (++block<8) begin();
        else {
            FreshPlayerPort.ENABLED.set(original);
            o.enableVsync().set(vsync); o.framerateLimit().set(limit);
            mc.stop();
        }
    }
    private void begin() {
        enabled = block%4==1 || block%4==2;
        FreshPlayerPort.ENABLED.set(enabled);
        start=System.nanoTime(); last=0; n=0;
    }
}
