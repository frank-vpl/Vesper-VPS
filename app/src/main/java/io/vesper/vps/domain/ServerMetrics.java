package io.vesper.vps.domain;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** A single read-only remote sample. Negative measurements indicate unavailable data. */
public final class ServerMetrics {
    public final String os, distributionId, arch, kernel, model, vendor, cache, tasks;
    public final long logical, cores, uptimeSeconds;
    public final double mhz, cpu, ioWait, steal, load1, load5, load15;
    public final double memoryTotal, memoryAvailable, memoryUsed, swapTotal, swapUsed;
    public final double diskTotal, diskUsed, diskAvailable, received, sent, receiveRate, sendRate;

    private static final Pattern CONTROL = Pattern.compile("[\\p{Cc}\\p{Cf}\\p{Zl}\\p{Zp}]");
    private static final Pattern DECIMAL = Pattern.compile("[0-9]{1,20}(?:[.][0-9]{1,9})?");
    private static String value(Map<String, String> fields, String key) {
        String text = fields.get(key);
        return text == null ? "" : text;
    }
    private static double number(String text) {
        return DECIMAL.matcher(text).matches() ? Double.parseDouble(text) : -1;
    }
    private static double metric(Map<String, String> fields, String key) {
        return number(value(fields, key));
    }
    private static double kib(Map<String, String> fields, String key) {
        double n = metric(fields, key);
        return n < 0 ? -1 : n * 1024;
    }
    private static double used(double total, double free) {
        return total >= free && free >= 0 ? total - free : -1;
    }
    private static double rate(double a, double b, double seconds) {
        return seconds > 0 && b >= a && a >= 0 ? (b - a) / seconds : -1;
    }
    private static double[] cpuSample(String before, String after) {
        String[] a = before.split("\\s+"), b = after.split("\\s+");
        double[] missing = {-1, -1, -1};
        if (a.length < 4 || a.length != b.length) return missing;
        // Linux includes guest and guest_nice in user/nice. Only sum the first eight counters.
        double[] delta = new double[8];
        double sum = 0;
        for (int i = 0; i < Math.min(a.length, 8); i++) {
            double first = number(a[i]), last = number(b[i]);
            if (first < 0 || last < first) return missing;
            delta[i] = last - first;
            sum += delta[i];
        }
        if (sum == 0) return missing;
        double busy = delta[0] + delta[1] + delta[2] + delta[5] + delta[6];
        return new double[] {100 * busy / sum, a.length > 4 ? 100 * delta[4] / sum : -1,
            a.length > 7 ? 100 * delta[7] / sum : -1};
    }

    /** Parse only tagged fields. A truncated probe must never replace a valid reading. */
    public static ServerMetrics parse(String output) {
        if (output.length() > 32768) throw new IllegalArgumentException("Oversized metrics");
        Map<String, String> f = new HashMap<>();
        for (String line : output.split("\n")) {
            int split = line.indexOf('=');
            if (split <= 0 || split > 24 || line.length() > 256) continue;
            String content = line.substring(split + 1).trim();
            if (CONTROL.matcher(content).find()) continue;
            f.put(line.substring(0, split), content);
        }
        if (!"1".equals(f.get("vesper_end"))) throw new IllegalArgumentException("Incomplete metrics");
        return new ServerMetrics(f);
    }

    private ServerMetrics(Map<String, String> f) {
        String pretty = value(f, "PRETTY_NAME");
        if (pretty.isEmpty()) pretty = (value(f, "NAME") + " " + value(f, "VERSION_ID")).trim();
        os = pretty.isEmpty() ? value(f, "os") : pretty;
        distributionId = value(f, "ID");
        arch = value(f, "arch");
        kernel = value(f, "kernel");
        model = value(f, "model").isEmpty() ? value(f, "hardware") : value(f, "model");
        vendor = value(f, "vendor");
        cache = value(f, "cache");
        mhz = metric(f, "mhz");
        double online = metric(f, "online");
        logical = (long)(online > 0 ? online : metric(f, "threads"));
        cores = (long)metric(f, "cores");
        double[] sample = cpuSample(value(f, "first"), value(f, "last"));
        cpu = sample[0]; ioWait = sample[1]; steal = sample[2];
        String[] load = value(f, "load").split("\\s+");
        load1 = load.length == 3 ? number(load[0]) : -1;
        load5 = load.length == 3 ? number(load[1]) : -1;
        load15 = load.length == 3 ? number(load[2]) : -1;
        tasks = value(f, "tasks").matches("[0-9]{1,12}/[0-9]{1,12}") ? value(f, "tasks") : "";
        memoryTotal = kib(f, "MemTotal");
        double available = kib(f, "MemAvailable");
        if (available < 0 && kib(f, "MemFree") >= 0 && kib(f, "Buffers") >= 0 && kib(f, "Cached") >= 0)
            available = kib(f, "MemFree") + kib(f, "Buffers") + kib(f, "Cached");
        memoryAvailable = available <= memoryTotal ? available : -1;
        memoryUsed = used(memoryTotal, memoryAvailable);
        swapTotal = kib(f, "SwapTotal");
        swapUsed = used(swapTotal, kib(f, "SwapFree"));
        diskTotal = kib(f, "diskTotal");
        diskUsed = kib(f, "diskUsed");
        diskAvailable = kib(f, "diskAvailable");
        double begin = metric(f, "first_time"), end = metric(f, "last_time");
        uptimeSeconds = (long)(end >= 0 ? end : begin);
        double seconds = begin < 0 || end < 0 ? -1 : end - begin;
        received = metric(f, "last_rx");
        sent = metric(f, "last_tx");
        receiveRate = rate(metric(f, "first_rx"), received, seconds);
        sendRate = rate(metric(f, "first_tx"), sent, seconds);
        if (os.isEmpty() && kernel.isEmpty() && memoryTotal <= 0 && cpu < 0 && diskTotal <= 0)
            throw new IllegalArgumentException("No metrics available");
    }
}
