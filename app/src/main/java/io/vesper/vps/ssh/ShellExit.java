package io.vesper.vps.ssh;

/**
 * EOF, exit-status and channel close may arrive separately. An explicit exit
 * hint helps only if both channel and transport disappear without a status.
 * Never disconnect just because the user pressed Ctrl+D in a running program.
 */
public final class ShellExit {
    private static final long GRACE_MS = 5000;
    private static final String[] WORDS = {"exit", "logout"};
    private String prefix = "";
    private long deadline = -1;

    public synchronized void reset() { prefix = ""; deadline = -1; }

    /** Retain only prefixes of exit/logout, never a copy of the input line. */
    public synchronized void sent(String text, long now) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\r' || c == '\n') {
                if ("exit".equals(prefix) || "logout".equals(prefix)) deadline = now + GRACE_MS;
                prefix = "";
            } else if (c == 4) {
                deadline = now + GRACE_MS;
                prefix = "";
            } else {
                deadline = -1;
                if (c == 3 || c == 21) { prefix = ""; continue; }
                if (prefix == null) continue;
                if (c == '\b' || c == 127) {
                    if (!prefix.isEmpty()) prefix = prefix.substring(0,prefix.length()-1);
                    continue;
                }
                if (c == ' ' && prefix.isEmpty()) continue;
                String candidate = prefix + c;
                prefix = null;
                for (String word : WORDS) {
                    if (word.startsWith(candidate)) { prefix = candidate; break; }
                }
            }
        }
    }

    /** Called only after stream termination, after the SSH reader has had time to settle. */
    public synchronized boolean finished(int status, boolean transportUp, boolean channelEnded, long now) {
        return status != -1 || (transportUp && channelEnded) || (channelEnded && now <= deadline);
    }
}
