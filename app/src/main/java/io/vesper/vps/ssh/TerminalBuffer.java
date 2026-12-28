package io.vesper.vps.ssh;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Session-owned VT screen. The reader writes under a short lock. Drawing takes
 * references to visible rows only. Published rows are then copied on first write.
 * No Android dependencies, so packet splits and scrollback can be tested on a JVM.
 */
public final class TerminalBuffer {
    public static final class Ink {
        // Zero asks the renderer for the current theme's default. RGB colors are opaque.
        public final int fg, bg;
        public final boolean bold, underline, reverse;
        private Ink(int fg, int bg, boolean bold, boolean underline, boolean reverse) {
            this.fg = fg; this.bg = bg; this.bold = bold; this.underline = underline; this.reverse = reverse;
        }
    }
    private static final Ink NORMAL = new Ink(0, 0, false, false, false);
    private static final String[] ASCII = new String[128];
    static { for (int i = 0; i < ASCII.length; i++) ASCII[i] = String.valueOf((char)i); }

    public static final class Line {
        private final String[] chars; // null = blank, "" = trailing half of a wide character
        private final Ink[] styles;
        private boolean shared, wrapped;
        private Line(int width) {
            chars = new String[width]; styles = new Ink[width];
        }
        private Line(Line src) {
            chars = src.chars.clone(); styles = src.styles.clone(); wrapped = src.wrapped;
        }
        public Ink ink(int x) { return styles[x] == null ? NORMAL : styles[x]; }
        public String glyph(int x) { return chars[x] == null ? " " : chars[x]; }
        public int length() {
            int end = chars.length;
            while (end > 0 && chars[end-1] == null && styles[end-1] == null) end--;
            return end;
        }
        public String text() {
            StringBuilder result = new StringBuilder();
            int len = length();
            for (int x = 0; x < len; x++) result.append(glyph(x));
            return result.toString();
        }
        private void unlink(int x) {
            if (x > 0 && "".equals(chars[x])) { chars[x-1] = null; styles[x-1] = null; }
            if (x+1 < chars.length && "".equals(chars[x+1])) { chars[x+1] = null; styles[x+1] = null; }
        }
        private void erase(int from, int to, Ink style) {
            if (from >= to) return;
            unlink(from); unlink(to-1);
            Arrays.fill(chars, from, to, null);
            Arrays.fill(styles, from, to, style.bg == 0 ? null : style);
            if (to == chars.length) wrapped = false;
        }
        private void shift(int x, int n, boolean insert, Ink style) {
            int count = Math.min(chars.length - x, n);
            int dst = insert ? x + count : x;
            int src = insert ? x : x + count;
            int len = chars.length - x - count;
            System.arraycopy(chars, src, chars, dst, len);
            System.arraycopy(styles, src, styles, dst, len);
            erase(insert ? x : x + len, insert ? x + count : chars.length, style);
        }
    }

    public static final class Frame {
        public final Line[] lines;
        public final int columns, cursorX, cursorY;
        public final long first, oldest, live;
        private Frame(Screen s, long anchor, boolean visible) {
            oldest = s.top - s.count;
            live = s.top;
            first = anchor < 0 ? live : Math.max(oldest, Math.min(live, anchor));
            int delta = (int)(live - first);
            lines = new Line[s.page.length];
            columns = s.page[0].chars.length;
            for (int y = 0; y < lines.length; y++) {
                lines[y] = s.at(y - delta);
                lines[y].shared = true;
            }
            cursorX = Math.min(s.x, columns - 1);
            cursorY = visible && delta == 0 ? s.y : -1;
        }
    }

    /**
     * A selection pins row references, including scrollback, only while handles are visible.
     * Live output continues on the writer's copy-on-write screen. Cell boundaries avoid
     * splitting a surrogate pair, a combining sequence or either half of a wide glyph.
     */
    public static final class Selection {
        private final Screen frozen;
        private final int width;
        private int start, end; // inclusive cell indices relative to the oldest retained row

        private Selection(Screen screen) {
            frozen = new Screen(screen);
            width = frozen.page[0].chars.length;
        }
        public Frame frame(long anchor) { return new Frame(frozen, anchor, false); }
        private long oldest() { return frozen.top - frozen.count; }
        private Line row(int cell) { return frozen.at(cell / width - frozen.count); }
        private int index(long y, int x) {
            long line = Math.max(oldest(), Math.min(frozen.top + frozen.page.length - 1, y));
            return (int)(line - oldest()) * width + bound(x, 0, width - 1);
        }
        private int leading(int i) {
            return i % width > 0 && row(i).glyph(i % width).isEmpty() ? i - 1 : i;
        }
        private int trailing(int i) {
            return i % width < width - 1 && row(i).glyph(i % width + 1).isEmpty() ? i + 1 : i;
        }
        public long startRow() { return oldest() + start / width; }
        public long endRow() { return oldest() + end / width; }
        public int startColumn() { return start % width; }
        public int endColumn() { return end % width + 1; } // exclusive
        private boolean space(int i) { return " ".equals(row(i).glyph(i % width)); }
        public void word(long y, int x) {
            int cell = index(y, x);
            int length = row(cell).length();
            if (length > 0 && cell % width >= length) cell = cell - cell % width + length - 1;
            start = leading(cell);
            end = trailing(cell);
            if (space(start)) return;
            while (start > 0 && (start % width != 0 || row(start - 1).wrapped) && !space(start - 1)) start--;
            int size = (frozen.count + frozen.page.length) * width;
            while (end + 1 < size && (end % width != width - 1 || row(end).wrapped) && !space(end + 1)) end++;
        }
        public void move(boolean first, long y, int x) {
            int target = index(y, x);
            if (first) start = leading(Math.min(target, end));
            else end = trailing(Math.max(target, start));
        }
        public void all() {
            int last = frozen.page.length - 1;
            while (last > frozen.y && frozen.page[last].length() == 0) last--;
            start = 0;
            end = (frozen.count + last) * width + Math.max(0, frozen.page[last].length() - 1);
        }
        /** Null means the selection is too large for a safe clipboard transaction. */
        public String text(int limit) {
            StringBuilder result = new StringBuilder();
            for (int i = start / width; i <= end / width; i++) {
                Line line = frozen.at(i - frozen.count);
                int from = i == start / width ? startColumn() : 0;
                int to = Math.min(line.length(), i == end / width ? endColumn() : width);
                for (int x = from; x < to; x++) result.append(line.glyph(x));
                if (i < end / width && !line.wrapped) result.append('\n');
                if (result.length() > limit) return null;
            }
            return result.toString();
        }
    }

    public synchronized Selection selection() { return new Selection(s); }

    private static final class Screen {
        final Line[] page, history;
        int x, y, savedX, savedY, count, head, start, end;
        long top;
        Ink ink = NORMAL, savedInk = NORMAL;
        private Screen(Screen source) {
            page = source.page.clone();
            history = source.history.clone();
            count = source.count; head = source.head; top = source.top; y = source.y;
            for (Line line : page) line.shared = true;
            for (Line line : history) if (line != null) line.shared = true;
        }
        Screen(int cols, int rows, int limit) {
            page = new Line[rows];
            history = new Line[Math.max(0, limit - rows)];
            for (int i = 0; i < rows; i++) page[i] = new Line(cols);
            end = rows-1;
        }
        Line edit(int row) {
            if (page[row].shared) page[row] = new Line(page[row]);
            return page[row];
        }
        Line at(int index) {
            return index >= 0 ? page[index] : history[(head + index + history.length) % history.length];
        }
        void remember(Line line) {
            if (history.length == 0) return;
            history[head] = line;
            head = (head + 1) % history.length;
            count = Math.min(count+1, history.length);
            top++;
        }
        void save() { savedX = x; savedY = y; savedInk = ink; }
        void restore() { x = savedX; y = savedY; ink = savedInk; }
        void forget() { Arrays.fill(history, null); head = count = 0; }
    }

    private final int limit;
    private int cols, rows;
    private Screen s, main;
    private boolean cursor = true, autoWrap = true, insert, applicationKeys;
    private char high;
    private int state;
    private final StringBuilder sequence = new StringBuilder();

    public TerminalBuffer() { this(1500, 80); }
    public TerminalBuffer(int limit) { this(limit, 80); }
    public TerminalBuffer(int limit, int columns) {
        this.limit = bound(limit, 1, 10000);
        this.cols = bound(columns, 2, 512);
        this.rows = Math.min(24, this.limit);
        s = new Screen(cols, rows, this.limit);
    }
    public synchronized Frame frame(long anchor) { return new Frame(s, anchor, cursor); }
    public synchronized int columns() { return cols; }
    public synchronized int rows() { return rows; }
    public synchronized boolean applicationKeys() { return applicationKeys; }
    /** Return only the visible, echoed command at the end of a primary-screen prompt. */
    public synchronized CommandHistory.Prompt prompt() {
        if (main != null || !cursor || state != 0 || s.x < s.page[s.y].length()) return null;
        int first = s.y;
        while (first > -s.count && s.at(first - 1).wrapped) {
            if ((s.y - first) * cols > 512) return null;
            first--;
        }
        StringBuilder text = new StringBuilder();
        for (int y = first; y <= s.y; y++) text.append(s.at(y).text());
        return CommandHistory.parsePrompt(text.toString(), Math.min(cols - 1, s.x), s.y);
    }

    public synchronized void clear() {
        s = new Screen(cols, rows, main == null ? limit : rows);
        resetParser();
    }
    private void resetParser() {
        state = 0; high = 0; sequence.setLength(0);
        autoWrap = cursor = true; insert = applicationKeys = false;
    }
    public synchronized void newShell() {
        if (main != null) { s = main; main = null; }
        s.ink = NORMAL; s.start = 0; s.end = rows-1;
        resetParser();
    }
    private static int bound(int value, int lo, int hi) { return Math.max(lo, Math.min(hi, value)); }

    /** Reflow soft wraps on width changes. A height-only IME resize reuses rows. */
    public synchronized void resize(int width, int height) {
        width = bound(width, 2, 512);
        height = bound(height, 1, Math.min(limit, 256));
        if (width == cols && height == rows) return;
        if (main != null) main = resized(main, width, height, limit);
        s = resized(s, width, height, main == null ? limit : height);
        cols = width; rows = height;
    }
    private Screen resized(Screen old, int width, int height, int cap) {
        Screen next = new Screen(width, height, cap);
        List<Line> lines = new ArrayList<>();
        int last = rows-1;
        while (last > old.y && old.page[last].length() == 0) last--;
        int cy = 0, cx = 0, dx = 0;
        Line dest = null;
        for (int i = -old.count; i <= last; i++) {
            Line line = old.at(i);
            if (width == cols) {
                if (i == old.y) { cy = lines.size(); cx = old.x; }
                lines.add(line);
                continue;
            }
            if (dest == null) { dest = new Line(width); dx = 0; lines.add(dest); }
            int length = line.wrapped ? cols : line.length();
            if (i == old.y) length = Math.max(length, old.x);
            for (int j = 0; j < length; j++) {
                boolean wide = j+1 < cols && "".equals(line.chars[j+1]);
                if (dx == width || (wide && dx == width-1)) {
                    dest.wrapped = true;
                    dest = new Line(width); lines.add(dest); dx = 0;
                }
                if (i == old.y && j == old.x) { cy = lines.size()-1; cx = dx; }
                dest.chars[dx] = line.chars[j]; dest.styles[dx++] = line.styles[j];
            }
            if (i == old.y && old.x >= length) { cy = lines.size()-1; cx = dx; }
            if (!line.wrapped) dest = null;
        }
        int first = Math.max(0, Math.min(cy, lines.size() - height));
        for (int i = Math.max(0, first - next.history.length); i < first; i++) next.remember(lines.get(i));
        for (int i = first; i < Math.min(lines.size(), first+height); i++) next.page[i-first] = lines.get(i);
        next.y = cy-first; next.x = cx; next.ink = old.ink;
        next.savedY = bound(next.y + old.savedY - old.y, 0, height-1);
        next.savedX = Math.min(old.savedX, width-1); next.savedInk = old.savedInk;
        return next;
    }

    /** A text export is built only for an explicit copy/search operation. */
    public synchronized String snapshot() {
        StringBuilder text = new StringBuilder();
        int last = rows-1;
        while (last > s.y && s.page[last].length() == 0) last--;
        for (int i = -s.count; i <= last; i++) {
            Line line = s.at(i);
            text.append(line.text());
            if (!line.wrapped && i < last) text.append('\n');
        }
        return text.toString();
    }

    public synchronized void append(String packet) {
        for (int i = 0; i < packet.length(); i++) {
            char c = packet.charAt(i);
            if (high != 0) {
                char h = high; high = 0;
                if (Character.isLowSurrogate(c)) { write(Character.toCodePoint(h, c)); continue; }
                write(0xfffd);
            }
            if (state == 3 || state == 4) { // Ignore remote OSC, DCS, APC and PM payloads, including OSC 52.
                state = c == 7 || (state == 4 && c == '\\') ? 0 : c == 27 ? 4 : 3;
                continue;
            }
            if (c == 27) { state = 1; continue; }
            if (state == 1) {
                state = 0;
                switch (c) {
                    case '[': sequence.setLength(0); state = 2; break;
                    case ']': case 'P': case '_': case '^': state = 3; break;
                    case '(': case ')': case '*': case '+': case '#': state = 5; break;
                    case '7': s.save(); break;
                    case '8': s.restore(); break;
                    case 'D': advance(); break;
                    case 'E': s.x = 0; advance(); break;
                    case 'M': if (s.y == s.start) scroll(s.start,s.end,1,true); else s.y = Math.max(0,s.y-1); break;
                    case 'c': main = null; clear(); break;
                }
            } else if (state == 5) state = 0;
            else if (state == 2 || state == 6) {
                if (c >= '@' && c <= '~') {
                    if (state == 2) control(c, sequence.toString());
                    state = 0;
                } else if (sequence.length() < 128) sequence.append(c);
                else state = 6;
            } else switch (c) {
                case '\r': s.x = 0; break;
                case '\n': case 11: case 12: s.x = 0; advance(); break;
                case '\b': s.x = Math.max(0, s.x-1); break;
                case '\t': s.x = Math.min(cols-1, (s.x/8+1)*8); break;
                default: if (Character.isHighSurrogate(c)) high = c;
                    else if (!Character.isISOControl(c)) write(c);
            }
        }
    }

    private void advance() {
        if (s.y == s.end) scroll(s.start, s.end, 1, false);
        else s.y = Math.min(rows-1, s.y+1);
    }
    private void scroll(int from, int to, int n, boolean down) {
        int amount = Math.min(n, to-from+1);
        if (!down && from == 0 && to == rows-1) {
            for (int i = 0; i < amount; i++) s.remember(s.page[i]);
        }
        int offset = down ? from : from + amount;
        System.arraycopy(s.page, offset, s.page, down ? from + amount : from, to-from+1-amount);
        for (int i = 0; i < amount; i++) s.page[down ? from+i : to-i] = new Line(cols);
    }
    private void write(int cp) {
        int type = Character.getType(cp);
        if (type == Character.NON_SPACING_MARK || type == Character.ENCLOSING_MARK || cp == 0x200d) {
            Line line = s.edit(s.y);
            int x = s.x - 1;
            if (x >= 0 && "".equals(line.chars[x])) x--;
            if (x >= 0 && line.glyph(x).length() < 16) line.chars[x] = line.glyph(x) + new String(Character.toChars(cp));
            return;
        }
        int width = (cp >= 0x1100 && (cp <= 0x115f || (cp >= 0x2e80 && cp <= 0xa4cf) ||
            (cp >= 0xac00 && cp <= 0xd7a3) || (cp >= 0xf900 && cp <= 0xfaff) ||
            (cp >= 0xff01 && cp <= 0xff60) || (cp >= 0x1f300 && cp <= 0x1faff) ||
            (cp >= 0x20000 && cp <= 0x3fffd))) ? 2 : 1;
        if (s.x + width > cols) {
            if (autoWrap) { s.edit(s.y).wrapped = true; s.x = 0; advance(); }
            else s.x = cols-width;
        }
        Line line = s.edit(s.y);
        if (insert) line.shift(s.x, width, true, s.ink);
        line.unlink(s.x);
        if (width == 2) line.unlink(s.x+1);
        line.chars[s.x] = cp < ASCII.length ? ASCII[cp] : new String(Character.toChars(cp));
        line.styles[s.x++] = s.ink;
        if (width == 2) { line.chars[s.x] = ""; line.styles[s.x++] = s.ink; }
    }

    private void control(char cmd, String raw) {
        boolean privateMode = raw.startsWith("?");
        if (privateMode) raw = raw.substring(1);
        if (raw.startsWith(">") || raw.startsWith("!")) return;
        String[] parts = raw.split(";", -1);
        int[] a = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try { a[i] = bound(Integer.parseInt(parts[i]), 0, 10000); }
            catch (NumberFormatException ignored) { a[i] = 0; }
        }
        if (cmd == 'h' || cmd == 'l') {
            boolean on = cmd == 'h';
            for (int arg : a) {
                if (!privateMode) { if (arg == 4) insert = on; continue; }
                switch (arg) {
                    case 1: applicationKeys = on; break;
                    case 7: autoWrap = on; break;
                    case 25: cursor = on; break;
                    case 1048: if (on) s.save(); else s.restore(); break;
                    case 47: case 1047: case 1049:
                        if (on && main == null) { main = s; s = new Screen(cols, rows, rows); }
                        if (!on && main != null) { s = main; main = null; }
                        break;
                }
            }
            return;
        }
        if (privateMode) return;
        int n = Math.max(a[0], 1), x = Math.min(s.x, cols-1);
        int second = a.length > 1 ? a[1] : 0;
        switch (cmd) {
            case 'm': colors(a); break;
            case 'A': s.y = Math.max(0, s.y-n); s.x = x; break;
            case 'B': case 'e': s.y = Math.min(rows-1,s.y+n); s.x = x; break;
            case 'C': case 'a': s.x = Math.min(cols-1, x+n); break;
            case 'D': s.x = Math.max(0,x-n); break;
            case 'E': s.x = 0; s.y = Math.min(rows-1,s.y+n); break;
            case 'F': s.x = 0; s.y = Math.max(0,s.y-n); break;
            case 'G': case 96: s.x = Math.min(cols-1,n-1); break;
            case 'd': s.y = Math.min(rows-1,n-1); break;
            case 'H': case 'f': s.x = bound(second-1,0,cols-1); s.y = Math.min(rows-1,n-1); break;
            case 's': s.save(); break;
            case 'u': s.restore(); break;
            case 'J':
                if (a[0] == 3) { s.forget(); break; }
                if (a[0] == 2) { for (int i = 0; i < rows; i++) s.page[i] = new Line(cols); break; }
                if (a[0] == 0) {
                    s.edit(s.y).erase(x,cols,s.ink);
                    for (int i = s.y+1; i < rows; i++) s.page[i] = new Line(cols);
                } else if (a[0] == 1) {
                    for (int i = 0; i < s.y; i++) s.page[i] = new Line(cols);
                    s.edit(s.y).erase(0,x+1,s.ink);
                }
                break;
            case 'K': s.edit(s.y).erase(a[0] == 0 ? x : 0, a[0] == 1 ? x+1 : cols, s.ink); break;
            case 'X': s.edit(s.y).erase(x,Math.min(cols,x+n),s.ink); break;
            case 'P': case '@': s.edit(s.y).shift(x,n,cmd == '@',s.ink); break;
            case 'L': case 'M':
                if (s.y >= s.start && s.y <= s.end) scroll(s.y,s.end,n,cmd == 'L');
                break;
            case 'S': case 'T': scroll(s.start,s.end,n,cmd == 'T'); break;
            case 'r':
                int bottom = second == 0 ? rows : Math.min(rows, second);
                if (n < bottom) { s.start = n-1; s.end = bottom-1; s.x = s.y = 0; }
                break;
        }
    }

    private static final int[] BASE = {
        0x14162b,0xf07786,0x39c887,0xe9be69,0x71a1fc,0xc390eb,0x4dcad4,0xd4d8ea,
        0x878ea7,0xff98a0,0x65e7ac,0xffdb91,0x99bcff,0xdfb2ff,0x85e6ed,0xffffff
    };
    private static int channel(int v) { return v == 0 ? 0 : 55 + v*40; }
    private static int indexed(int n) {
        n = bound(n,0,255);
        if (n < 16) return 0xff000000 | BASE[n];
        if (n >= 232) return 0xff000000 | (8+(n-232)*10)*0x10101;
        n -= 16;
        return 0xff000000 | (channel(n/36)<<16) | (channel(n/6%6)<<8) | channel(n%6);
    }
    private void colors(int[] a) {
        Ink prev = s.ink;
        int fg = prev.fg, bg = prev.bg;
        boolean bold = prev.bold, underline = prev.underline, reverse = prev.reverse;
        for (int i = 0; i < a.length; i++) {
            int v = a[i];
            if (v == 0) { fg = bg = 0; bold = underline = reverse = false; }
            else if (v == 1 || v == 22) bold = v == 1;
            else if (v == 4 || v == 24) underline = v == 4;
            else if (v == 7 || v == 27) reverse = v == 7;
            else if (v == 39) fg = 0;
            else if (v == 49) bg = 0;
            else if (v >= 30 && v <= 37) fg = indexed(v-30);
            else if (v >= 90 && v <= 97) fg = indexed(v-82);
            else if (v >= 40 && v <= 47) bg = indexed(v-40);
            else if (v >= 100 && v <= 107) bg = indexed(v-92);
            else if ((v == 38 || v == 48) && i+1 < a.length) {
                int mode = a[++i], color;
                if (mode == 5 && i+1 < a.length) color = indexed(a[++i]);
                else if (mode == 2 && i+3 < a.length)
                    color = 0xff000000 | (Math.min(255,a[++i])<<16) | (Math.min(255,a[++i])<<8) | Math.min(255,a[++i]);
                else continue;
                if (v == 38) fg = color; else bg = color;
            }
        }
        s.ink = fg == 0 && bg == 0 && !bold && !underline && !reverse ? NORMAL :
                new Ink(fg,bg,bold,underline,reverse);
    }
}
