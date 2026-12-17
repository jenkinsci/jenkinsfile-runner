package io.jenkins.jenkinsfile.runner;

import hudson.cli.CLICommand;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.*;

public class CLILauncherTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private final RecordingCommand command = new RecordingCommand();

    @Test
    public void redirectsOnlyOneCommand() throws IOException {
        Path file = tmp.newFile("job config.xml").toPath();
        byte[] content = {0, 10, -1};
        Files.write(file, content);
        CLILauncher.runCommand(command, "foo <" + file);
        assertEquals(List.of("foo"), command.args);
        assertArrayEquals(content, command.bytes);
        assertThrows(IOException.class, command.stream::read);

        CLILauncher.runCommand(command, "foo a<b");
        assertSame(System.in, command.stream);
        assertEquals(List.of("foo", "a<b"), command.args);
    }

    @Test
    public void acceptsSeparatedPathWithoutCommandArguments() throws IOException {
        Path file = tmp.newFile().toPath();
        CLILauncher.runCommand(command, "< " + file);
        assertTrue(command.args.isEmpty());
        assertArrayEquals(new byte[0], command.bytes);
    }

    @Test
    public void rejectsInvalidInputBeforeRunningCommand() {
        assertThrows(IllegalArgumentException.class, () -> CLILauncher.runCommand(command, "foo < "));
        assertThrows(IllegalArgumentException.class, () -> CLILauncher.runCommand(command, "<one <two"));
        assertThrows(IOException.class, () -> CLILauncher.runCommand(command, "<" + tmp.getRoot() + "/missing"));
        assertNull(command.stream);
    }

    private static class RecordingCommand extends CLICommand {
        List<String> args;
        InputStream stream;
        byte[] bytes;

        @Override
        public int main(List<String> args, Locale locale, InputStream in, PrintStream out, PrintStream err) {
            this.args = args;
            stream = in;
            if (in != System.in) {
                try {
                    bytes = in.readAllBytes();
                } catch (IOException e) {
                    throw new AssertionError(e);
                }
            }
            return 0;
        }

        @Override
        public String getShortDescription() {
            return "Record input";
        }

        @Override
        protected int run() {
            return 0;
        }
    }
}
