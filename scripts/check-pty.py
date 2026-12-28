"""Check the production terminal engine against a local interactive Bash PTY."""

import errno
import os
import pty
import select
import subprocess
import tempfile
import time
from pathlib import Path


SOURCE = Path(__file__).resolve().parents[1] / "app/src/main/java/io/vesper/vps/ssh"
PROMPT = "demo@local:~# "
CASES = {"explicit": (b"exit\r", 0), "eof": (b"\x04", 0), "nonzero": (b"exit 7\r", 7)}


def read_until(fd, delimiter=None):
    """Wait for a specific echo, or the end of the stream with no delimiter."""
    data = bytearray()
    deadline = time.monotonic() + 5
    while time.monotonic() < deadline:
        if not select.select([fd], [], [], 0.1)[0]:
            continue
        try:
            chunk = os.read(fd, 4096)
        except OSError as error:
            if error.errno != errno.EIO:
                raise
            chunk = b""
        if not chunk:
            if delimiter is None:
                return data
            raise EOFError("Bash closed before the expected text arrived")
        data.extend(chunk)
        if delimiter and delimiter in data:
            return data
    raise TimeoutError("Bash failed to respond")


def capture(path, name, payload, expected):
    pid, fd = pty.fork()
    if pid == 0:
        os.chdir(path)
        os.execve("/bin/bash", ["bash", "--noprofile", "--norc", "-i"], {
            "TERM": "xterm-256color", "HOME": str(path), "PATH": "/usr/bin:/bin",
            "HISTFILE": "/dev/null", "PS1": PROMPT, "LANG": "C",
        })
    try:
        screen = read_until(fd, PROMPT.encode())
        os.write(fd, b"ap")
        screen.extend(read_until(fd, b"ap"))
        (path / f"{name}.frame").write_bytes(screen)
        os.write(fd, b"\x15" + payload)  # Ctrl+U clears the partial command.
        read_until(fd)
    finally:
        os.close(fd)
        result = os.waitstatus_to_exitcode(os.waitpid(pid, 0)[1])
    if result != expected:
        raise AssertionError(f"{name} returned {result} instead of {expected}")
    (path / f"{name}.status").write_text(str(result))
    (path / f"{name}.input").write_bytes(payload)


CHECK = r"""
import io.vesper.vps.ssh.*;
import java.nio.file.*;

public class Check {
    public static void main(String[] args) throws Exception {
        for (String id : args) {
            TerminalBuffer buffer = new TerminalBuffer();
            buffer.append(Files.readString(Path.of(id + ".frame")));
            CommandHistory history = new CommandHistory();
            history.read("apt install example\napt update\n", false, false);
            var prompt = buffer.prompt();
            if (prompt == null || !prompt.prefix.equals("ap") ||
                    !history.suggest(prompt.prefix).get(0).equals("apt update"))
                throw new AssertionError("prompt " + buffer.snapshot());

            ShellExit end = new ShellExit();
            String text = Files.readString(Path.of(id + ".input"));
            for (char c : text.toCharArray()) end.sent(String.valueOf(c), 100);
            int status = Integer.parseInt(Files.readString(Path.of(id + ".status")));
            if (!end.finished(status, false, true, 500)) throw new AssertionError(id);
            if (!end.finished(-1, true, true, 500)) throw new AssertionError(id + " without status");
            System.out.println("OK Bash PTY " + id + ", exit status " + status + ", prompt and exit checks passed");
        }
    }
}
"""


if __name__ == "__main__":
    with tempfile.TemporaryDirectory() as tmp:
        path = Path(tmp).resolve()
        for name, (payload, expected) in CASES.items():
            capture(path, name, payload, expected)
        (path / "Check.java").write_text(CHECK)
        sources = [SOURCE / f"{n}.java" for n in ("ShellExit", "TerminalBuffer", "CommandHistory")]
        subprocess.run(["java", "-m", "jdk.compiler/com.sun.tools.javac.Main", "-encoding", "UTF-8",
                        "-d", path, "Check.java", *sources], cwd=path, check=True)
        subprocess.run(["java", "-cp", path, "Check", *CASES], cwd=path, check=True)
