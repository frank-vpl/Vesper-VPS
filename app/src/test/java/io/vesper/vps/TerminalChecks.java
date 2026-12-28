package io.vesper.vps;

import io.vesper.vps.ssh.TerminalBuffer;
import java.util.Random;

/** Dependency-free regression suite, also run from CoreTest under Gradle. */
public final class TerminalChecks {
    private static void equal(Object expected, Object actual) {
        if (!expected.equals(actual)) throw new AssertionError("Expected ["+expected+"] got ["+actual+"]");
    }
    public static void main(String[] args) {
        TerminalBuffer b = new TerminalBuffer();
        b.append("hello\rbye\033[");
        b.append("K\n\033[32mworld\033[0m");
        equal("bye\nworld",b.snapshot());
        equal(0xff39c887, b.frame(-1).lines[1].ink(0).fg);
        TerminalBuffer tiny = new TerminalBuffer(3,10);
        tiny.append("one\ntwo\nthree\nfour\nfive");
        equal("three\nfour\nfive",tiny.snapshot());

        b.clear(); b.resize(16, 3);
        b.append("\033[1;4;38;2;7;64;119;48;5;196mHi\033[m!");
        TerminalBuffer.Frame before = b.frame(-1);
        TerminalBuffer.Ink ink = before.lines[0].ink(0);
        equal(true,ink.bold && ink.underline);
        equal(0xff074077,ink.fg); equal(0xffff0000,ink.bg);
        equal(0,before.lines[0].ink(2).fg);
        b.append("\rOK");
        equal("Hi!",before.lines[0].text()); equal("OK!",b.snapshot());
        equal(true, before.lines[1] == b.frame(-1).lines[1]);

        b.append("\033[?1049h\033[?25l\033[2;3Htask\033[?1h");
        equal("\n  task",b.snapshot()); equal(-1,b.frame(-1).cursorY);
        equal(true,b.applicationKeys());
        b.append("\033[?1049l\033[?25h\033[?1l");
        equal("OK!",b.snapshot()); equal(2,b.frame(-1).cursorX);
        equal(false,b.applicationKeys());
        b.clear(); b.append("ab\033]0;ignored title\033"); b.append("\\cd\033]52;c;ignored\007!");
        equal("abcd!",b.snapshot());
        b.append("\033[3G\033[2P\033[1@X");
        equal("abX!", b.snapshot());
        b.clear(); b.append("0\n1\n2\n3\n4");
        TerminalBuffer.Frame pinned = b.frame(1);
        equal("1", pinned.lines[0].text());
        b.append("\n5");
        equal("1", b.frame(pinned.first).lines[0].text());
        equal("3",b.frame(-1).lines[0].text());
        b.append("\033[3J"); equal("3\n4\n5",b.snapshot());
        b.append("\033[H\033[2Jroot$ ");
        equal("root$ ",b.snapshot());

        b.clear(); b.resize(6,5); b.append("0123456789\nsecond\nthird");
        b.resize(4,2); equal("0123456789\nsecond\nthird",b.snapshot());
        equal(1,b.frame(-1).cursorX); equal(1,b.frame(-1).cursorY);
        b.resize(30,8); equal("0123456789\nsecond\nthird",b.snapshot());
        equal(5,b.frame(-1).cursorX); equal(2,b.frame(-1).cursorY);
        b.clear(); b.append("e\u0301中\ud83d"); b.append("\ude80!");
        equal("e\u0301中🚀!",b.snapshot()); equal(6,b.frame(-1).cursorX);
        b.clear(); b.resize(12,4); b.append("head\nold\nmid\nfoot\033[2;3r\033[3;1H\nnew");
        equal("head\nmid\nnew\nfoot",b.snapshot());

        // Random partial controls, resizes and alternate screen changes.
        Random random = new Random(217);
        String[] parts = {"\033[?1049h", "\033[?1049l", "\033[0m", "\033[", ";", "hello", "\033[99999999999C",
                "\033[4;6r","\0337","\0338","界","\n","\b","\t","\r","\033[2J","\033[3P","\033[L","\033[M",
                "\033[1;35m", "\033[31;47H", "\033[50@", "!", "\033[?7l", "\033[?7h", "\033[K", "\033[2K"};
        for (int i=0; i<50000; i++) {
            if (random.nextInt(50)==0) b.resize(2+random.nextInt(80),1+random.nextInt(30));
            b.append(parts[random.nextInt(parts.length)]);
            if (i%29==0) {
                TerminalBuffer.Frame frame = b.frame(-1);
                equal(true, frame.cursorX >= 0 && frame.cursorX < frame.columns);
                equal(true, frame.cursorY >= -1 && frame.cursorY < frame.lines.length);
            }
        }
        b.clear(); b.resize(80,24);
        for (int i=0; i<100000; i++) b.append("output " + i + " ok\r\n");
        equal(1500L,b.frame(-1).live - b.frame(-1).oldest + 24);
        equal("output 99999 ok",b.frame(-1).lines[22].text());
        equal(24, b.frame(-1).lines.length);
        TerminalBuffer.Frame stable = b.frame(-1);
        // Keep a frame in use while an independent reader edits and resizes.
        Thread reader = new Thread(() -> {
            for (int i = 0; i < 5000; i++) {
                if (i % 500 == 0) b.resize(36 + (i / 500), 18 + (i / 500));
                b.append("\033[1mstream\033[0m #"+i+"\r\n");
            }
        });
        reader.start();
        while (reader.isAlive()) {
            TerminalBuffer.Frame sample = b.frame(-1);
            for (TerminalBuffer.Line row : sample.lines) {
                equal(true, row.length() <= sample.columns);
                row.glyph(sample.columns - 1);
            }
            Thread.yield();
        }
        try { reader.join(); } catch (InterruptedException err) { throw new AssertionError(err); }
        equal("output 99999 ok", stable.lines[22].text());
        equal("stream #4999", b.frame(-1).lines[25].text());
        System.out.println("Terminal checks passed, including 50,000 randomized steps and 100,000 lines.");
    }
}
