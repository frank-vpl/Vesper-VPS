package io.vesper.vps.ssh;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Per-terminal, memory-only list. It accepts shell history and server-echoed lines, never raw keystrokes. */
public final class CommandHistory {
    public static final int MAX_BYTES = 65536;
    private static final int LIMIT = 400;
    private static final Pattern SINGLE_LINE = Pattern.compile("[a-zA-Z0-9_./~][^\\p{Cc}\\p{Cf}\\p{Zl}\\p{Zp}]*");
    private static final Pattern ZSH = Pattern.compile("^: [0-9]+:[0-9]+;");
    private static final Pattern PROMPT = Pattern.compile("^.{0,240}?[#$%❯➜>] +");
    private static final Pattern PRIVATE = Pattern.compile(
        "(?i)(passw(?:or)?d|passwd|passphrase|secret|token|authorization|api[-_]?key|private[-_]?key|bearer |" +
        "://[^ /]+@|--?password|(?:^|\\s)-p\\S{5,}|(?:^|\\s)(?:export\\s+)?[A-Za-z_][A-Za-z_0-9]*=|" +
        "\\b(?:sshpass|login|mysqladmin)\\b|[A-Za-z0-9_+/=-]{36,})"
    );
    private final LinkedHashSet<String> commands = new LinkedHashSet<>();

    public static final class Prompt {
        public final String line, prefix;
        public final int x, y;
        private Prompt(String line, String prefix, int x, int y) {
            this.line = line; this.prefix = prefix; this.x = x; this.y = y;
        }
        public boolean same(Prompt other) {
            return other != null && x == other.x && y == other.y && line.equals(other.line);
        }
    }
    static Prompt parsePrompt(String line, int x, int y) {
        Matcher m = PROMPT.matcher(line);
        if (!m.find()) return null;
        String prefix = line.substring(m.end());
        if (prefix.length() > 256 || PRIVATE.matcher(prefix).find()) return null;
        return new Prompt(line, prefix, x, y);
    }

    private static boolean eligible(String line) {
        if (line.length() < 3 || line.length() > 256 || line.endsWith("\\")
                || !SINGLE_LINE.matcher(line).matches()
                || line.indexOf('\ufffd') >= 0 || PRIVATE.matcher(line).find()) return false;
        return !line.equals("exit") && !line.equals("logout") && !line.equals("clear");
    }
    public synchronized void add(String command) {
        if (!eligible(command)) return;
        commands.remove(command);
        commands.add(command);
        if (commands.size() > LIMIT) commands.remove(commands.iterator().next());
    }
    public synchronized void read(String data, boolean clipped, boolean fish) {
        // An arbitrary byte offset can split a UTF-8 character or an entire command.
        String[] lines = data.split("\n");
        boolean continuation = false;
        for (int i = clipped ? 1 : 0; i < lines.length; i++) {
            String cmd = lines[i];
            if (cmd.endsWith("\r")) cmd = cmd.substring(0,cmd.length()-1);
            if (fish) {
                if (!cmd.startsWith("- cmd: ")) continue;
                cmd = cmd.substring(7);
                if (cmd.contains("\\n")) continue;
            } else {
                cmd = ZSH.matcher(cmd).replaceFirst("");
                boolean previous = continuation;
                continuation = cmd.endsWith("\\");
                if (previous || continuation) continue;
            }
            add(cmd);
        }
    }
    public synchronized List<String> suggest(String prefix) {
        if (prefix.length() < 2 || prefix.trim().isEmpty()) return Collections.emptyList();
        ArrayList<String> result = new ArrayList<>(3);
        for (String cmd : commands) {
            if (cmd.length() > prefix.length() && cmd.startsWith(prefix)) {
                if (result.size() == 3) result.remove(0);
                result.add(cmd);
            }
        }
        Collections.reverse(result);
        return result;
    }
    public synchronized void clear() { commands.clear(); }
}
