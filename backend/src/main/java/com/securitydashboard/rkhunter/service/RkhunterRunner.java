package com.securitydashboard.rkhunter.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class RkhunterRunner {
  private RkhunterRunner() {}

  public record ExecResult(
      Instant startedAt,
      Instant finishedAt,
      long durationMs,
      int exitCode,
      String stdout,
      String stderr) {}

  public static ExecResult run(String command, boolean sudoNonInteractive) throws IOException, InterruptedException {
    // We run via /bin/sh -lc so the command string is identical to what an admin would run.
    // This assumes the backend runs on Linux.
    List<String> cmd = new ArrayList<>();
    cmd.add("/bin/sh");
    cmd.add("-lc");
    if (sudoNonInteractive && command.stripLeading().startsWith("sudo ")) {
      // Ensure sudo won't prompt for password and hang the web request.
      cmd.add(command.replaceFirst("^\\s*sudo\\s+", "sudo -n "));
    } else {
      cmd.add(command);
    }

    ProcessBuilder pb = new ProcessBuilder(cmd);
    pb.redirectErrorStream(false);
    Instant startedAt = Instant.now();
    Process p = pb.start();

    String stdout;
    String stderr;
    try (InputStream out = p.getInputStream(); InputStream err = p.getErrorStream()) {
      stdout = slurp(out);
      stderr = slurp(err);
    }

    int exitCode = p.waitFor();
    Instant finishedAt = Instant.now();
    long durationMs = Duration.between(startedAt, finishedAt).toMillis();
    return new ExecResult(startedAt, finishedAt, durationMs, exitCode, stdout, stderr);
  }

  private static String slurp(InputStream is) throws IOException {
    StringBuilder sb = new StringBuilder();
    try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
      String line;
      while ((line = br.readLine()) != null) {
        sb.append(line).append('\n');
      }
    }
    return sb.toString();
  }
}

