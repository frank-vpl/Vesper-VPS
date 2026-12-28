package io.vesper.vps;

import io.vesper.vps.domain.ServerMetrics;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

/** Dependency-free Linux probe checks. Run with --stdin to verify a local shell response. */
public final class MetricsChecks {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Unexpected Linux metric");
    }
    private static void reject(String text) {
        try {
            ServerMetrics.parse(text);
            throw new AssertionError("Invalid sample accepted");
        } catch (IllegalArgumentException expected) { }
    }
    public static void verify() {
        String ubuntu = "PRETTY_NAME=Ubuntu 24.04.2 LTS\nID=ubuntu\narch=x86_64\n" +
            "kernel=6.8.0-52-generic\nmodel=Example CPU\nvendor=Test\nonline=8\ncores=4\nmhz=2200.50\n" +
            "first=10 0 20 30 0 0 0 0 80 20\nlast=40 0 30 75 5 0 2 8 100 30\n" +
            "load=0.25 0.50 1.50\ntasks=2/148\nMemTotal=1024\nMemAvailable=400\n" +
            "SwapTotal=512\nSwapFree=128\ndiskTotal=8192\ndiskUsed=3000\ndiskAvailable=5000\n" +
            "first_time=987.25\nlast_time=988.50\nfirst_rx=100\nlast_rx=1350\nfirst_tx=500\nlast_tx=750\n";
        ServerMetrics m = ServerMetrics.parse(ubuntu + "vesper_end=1\n");
        check(m.os.equals("Ubuntu 24.04.2 LTS") && m.distributionId.equals("ubuntu"));
        check(m.model.equals("Example CPU") && m.logical == 8 && m.cores == 4 && m.mhz == 2200.5);
        check(m.cpu == 42 && m.ioWait == 5 && m.steal == 8);
        check(m.load5 == .5 && m.tasks.equals("2/148") && m.uptimeSeconds == 988);
        check(m.memoryUsed == 624 * 1024 && m.swapUsed == 384 * 1024 && m.diskUsed == 3000 * 1024);
        check(m.receiveRate == 1000 && m.sendRate == 200);
        ServerMetrics partial = ServerMetrics.parse("NAME=Alpine Linux\nVERSION_ID=3.22\n" +
            "MemTotal=888\nMemFree=2\nCached=3\nBuffers=1\nSwapTotal=0\nthreads=2\n" +
            "first=30 0 0 4\nlast=10 0 0 4\nmodel=bad\u202econtrol\n" +
            "last_rx=12\nfirst_rx=18\nlast_time=5\nfirst_time=4\nvesper_end=1");
        check(partial.os.equals("Alpine Linux 3.22") && partial.logical == 2 && partial.model.isEmpty());
        check(partial.cpu < 0 && partial.receiveRate < 0 && partial.memoryAvailable == 6144);
        check(partial.diskTotal < 0 && partial.swapTotal == 0);
        reject(ubuntu);
        reject("vesper_end=1");
        reject("MemTotal=NaN\nvesper_end=1");
        System.out.println("CPU deltas, Linux distribution, load, memory, swap, disk and network checks passed.");
    }
    public static void main(String[] args) {
        if (args.length == 0) { verify(); return; }
        String text = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))
            .lines().collect(Collectors.joining("\n"));
        ServerMetrics sample = ServerMetrics.parse(text);
        check(!sample.os.isEmpty() && !sample.kernel.isEmpty() && !sample.arch.isEmpty());
        check(sample.cpu >= 0 && sample.cpu <= 100 && sample.logical > 0);
        check(sample.memoryTotal > 0 && sample.diskTotal > 0 && sample.uptimeSeconds > 0);
        System.out.println("Local Linux metrics probe passed.");
    }
}
