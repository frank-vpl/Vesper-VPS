package io.vesper.vps;

import io.vesper.vps.ssh.TerminalBuffer;
import java.util.Random;
import io.vesper.vps.ssh.CommandHistory;
import io.vesper.vps.ssh.ShellExit;
import java.util.Arrays;

/** Dependency-free regression suite, also run from CoreTest under Gradle. */
public final class TerminalChecks {
    private static void equal(Object expected, Object actual) {
        if (!expected.equals(actual)) throw new AssertionError("Expected ["+expected+"] got ["+actual+"]");
    }
    private static void shellTermination() {
        ShellExit e = new ShellExit();
        // Nonzero exit codes are also deliberate terminations.
        equal(true,e.finished(0,false,true,100));
        equal(true,e.finished(17,false,false,100));
        equal(true,e.finished(-1,true,true,100));
        equal(false,e.finished(-1,false,true,100));
        equal(false,e.finished(-1,true,false,100));
        for (String part : new String[]{"e","x","i","t","\r"}) e.sent(part, 120);
        equal(true,e.finished(-1,false,true,410));
        equal(false,e.finished(-1,false,false,410));
        equal(false,e.finished(-1,false,true,6200));
        e.reset();
        e.sent("\004", 230);
        equal(true,e.finished(-1,false,true,460));
        equal(false,e.finished(-1,true,false,460)); // Ctrl+D consumed by interactive app
        e.sent("whoami\r", 455);
        equal(false,e.finished(-1,false,true,600));
        e.sent("echo exit\r", 690);
        equal(false,e.finished(-1,false,true,710));
        e.sent("logout\n", 890);
        equal(true,e.finished(-1,false,true,930));
        e.reset();
        equal(false,e.finished(-1,false,true,970));
    }

    private static void commandCompletion() {
        CommandHistory h = new CommandHistory();
        h.read("apt upgrade\napt update\n#1700000000\napt clean\napt install nginx\napt update\n", false, false);
        equal(Arrays.asList("apt update","apt install nginx","apt clean"),h.suggest("ap"));
        equal(0,h.suggest("a").size());
        equal(0,h.suggest("apt update").size());
        equal("t update",h.suggest("ap").get(0).substring(2));
        h.read(": 1700000001:0;du -sh /tmp\r\n",false,false);
        equal("du -sh /tmp",h.suggest("du").get(0));
        h.read("- cmd: systemctl status nginx\n  when: 111\n",false,true);
        equal("systemctl status nginx",h.suggest("sy").get(0));
        h.read("partial line\npwd\n",true,false);
        equal(0,h.suggest("pa").size());
        equal("pwd",h.suggest("pw").get(0));
        h.read("echo --token hidden\necho abc\033[2J\necho abc\u202Edef\necho ok\\\necho more\n"+
               "echo --password=x\necho https://user:pass@example.org/\necho a\tb\necho a\u0085b\n",false,false);
        equal(0,h.suggest("ec").size());
        CommandHistory separate = new CommandHistory();
        equal(0,separate.suggest("ap").size());
        h.clear();
        equal(0,h.suggest("ap").size());
        TerminalBuffer b = new TerminalBuffer();
        b.resize(12,3);
        b.append("\033[32mroot@server:~#\033[0m ap");
        CommandHistory.Prompt p = b.prompt();
        equal("ap", p.prefix);
        equal(true,p.same(b.prompt()));
        b.append("t");
        equal(false,p.same(b.prompt())); // stale suggestion
        b.append("\033[D");
        equal(true,b.prompt()==null); // mid-line edit
        b.append("\033[?1049hroot# hi");
        equal(true,b.prompt()==null); // full-screen program
        b.append("\033[?1049l\r\nPassword: ");
        equal(true,b.prompt()==null);
        b.append("\r\nuser$ ec");
        equal("ec",b.prompt().prefix);
        b.append("\033[?25l");
        equal(true,b.prompt()==null);
        System.out.println("Exit / Ctrl+D, transport loss, prompt detection and history checks passed.");
    }
    private static void selection() {
        TerminalBuffer b = new TerminalBuffer(8, 8);
        b.resize(8, 3);
        b.append("alpha beta gamma\r\n\r\nabc界e\u0301!");
        TerminalBuffer.Selection range = b.selection();
        long first = range.frame(-1).oldest;
        range.word(first + 1, 0); // beta spans a soft wrap
        equal("beta", range.text(30));
        equal(first, range.startRow());
        equal(6, range.startColumn());
        equal(2, range.endColumn());
        range.move(false, first + 3, 4); // trailing cell of wide character
        equal("beta gamma\n\nabc界", range.text(30));
        range.move(true, first + 3, 4);
        equal("界", range.text(30));
        range.move(false, first + 3, 5);
        equal("界e\u0301", range.text(30));
        range.move(true, first + 9, 7);
        equal("e\u0301", range.text(30));
        range.all();
        equal(b.snapshot(), range.text(1000));
        equal(true, range.text(3) == null);
        String pinned = range.text(1000);
        b.append("\rchanged\r\n");
        for (int i = 0; i < 30; i++) b.append("new data\r\n");
        b.resize(15, 5);
        b.clear();
        equal(pinned, range.text(1000));
        equal("alpha be", range.frame(first).lines[0].text());
        b.append("one\r\ntwo\r\nthree");
        range = b.selection();
        range.word(1, 14); // whitespace after line selects final word
        equal("two", range.text(100));
        range.move(true, 0, 1);
        range.move(false, 2, 1);
        equal("ne\ntwo\nth", range.text(100));
        b.append("\033[?1049hscreen");
        range = b.selection();
        range.all();
        equal("screen", range.text(100));
        b.append("\033[?1049l");
        equal("screen", range.text(100));
        System.out.println("Selection, scrollback, wrap, Unicode and live-output isolation checks passed.");
    }
    public static void main(String[] args) {
        selection();
        shellTermination();
        commandCompletion();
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
