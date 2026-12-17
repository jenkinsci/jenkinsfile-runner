package io.jenkins.jenkinsfile.runner;

import hudson.cli.CLICommand;
import hudson.security.ACL;
import io.jenkins.jenkinsfile.runner.bootstrap.commands.RunCLICommand;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sets up a Jenkins environment that provides an interactive CLI.
 */
public class CLILauncher extends JenkinsLauncher<RunCLICommand> {
    private static final Pattern REDIRECT = Pattern.compile("(?<!\\S)<");

    public CLILauncher(RunCLICommand command) {
        super(command);
    }

    @Override
    protected int doLaunch() throws Exception {
        // so that the CLI has all the access to the system
        ACL.as2(ACL.SYSTEM2);

        BufferedReader commandIn = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        String line;
        System.out.printf("Connected to Jenkins!%nType 'help' for a list of available commands, or 'exit' to quit.%n");
        System.out.print(" > ");
        while ((line = commandIn.readLine()) != null) {
            if(line.equalsIgnoreCase("exit")) {
                break;
            } else if(line.isEmpty()) {
                continue;
            }
            tryRunCommand(line);
            System.out.print(" > ");
        }
        System.out.println("bye");
        return 0;
    }

    private void tryRunCommand(String commandLine) {
        try {
            String[] parts = commandLine.split(" ", 2);
            CLICommand command = CLICommand.clone(parts[0]);
            if(command == null) {
                System.err.println("No such command, try 'help'.");
                return;
            }
            runCommand(command, parts.length > 1 ? parts[1] : "");
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Invalid command input: " + e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("An unexpected error occurred executing this command.");
        }
    }

    static void runCommand(CLICommand command, String args) throws IOException {
        Matcher redirect = REDIRECT.matcher(args);
        if (!redirect.find()) {
            command.main(arguments(args), Locale.getDefault(), System.in, System.out, System.err);
            return;
        }

        List<String> commandArgs = arguments(args.substring(0, redirect.start()));
        String path = args.substring(redirect.end()).strip();
        if (path.isEmpty() || redirect.find()) {
            throw new IllegalArgumentException("Expected one input file after <");
        }
        try (InputStream input = Files.newInputStream(Path.of(path))) {
            command.main(commandArgs, Locale.getDefault(), input, System.out, System.err);
        }
    }

    private static List<String> arguments(String args) {
        return args.isEmpty() ? List.of() : Arrays.asList(args.split(" "));
    }

    @Override
    protected String getThreadName() {
        return "Jenkins CLI";
    }
}
