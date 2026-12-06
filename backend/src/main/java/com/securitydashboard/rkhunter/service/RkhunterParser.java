package com.securitydashboard.rkhunter.service;

import com.securitydashboard.rkhunter.domain.ScanStatus;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class RkhunterParser {
  private RkhunterParser() {
  }

  public record ParsedWarning(String code, String title, short severity, int occurrences, String sampleLine) {
  }

  public record ParsedScan(ScanStatus status, Integer totalFilesChecked, List<ParsedWarning> warnings) {
  }

  private static final Pattern FILES_CHECKED = Pattern.compile("(?i)\\bfiles\\s+checked\\b\\s*:?\\s*(\\d+)");

  public static ParsedScan parse(String stdout, String stderr) {
    // Primary signal comes from stdout; stderr only affects ERROR classification.
    String combined = (stdout == null ? "" : stdout) + "\n" + (stderr == null ? "" : stderr);

    Integer filesChecked = parseFilesChecked(combined);

    // Count warnings based on common rkhunter tokens.
    // rkhunter output varies, so we keep this deliberately conservative and easy to
    // evolve.
    Map<String, MutableAgg> agg = new HashMap<>();
    boolean foundToken = false;
    boolean warningToken = false;

    for (String line : combined.split("\\R")) {
      String l = line.strip();
      if (l.isEmpty())
        continue;

      String lower = l.toLowerCase(Locale.ROOT);
      boolean isFound = lower.contains("[ found ]") || (lower.contains("rootkit") && lower.contains("found"));
      boolean isWarning = lower.contains("[ warning ]") || lower.contains("warning:");

      if (isFound)
        foundToken = true;
      if (isWarning)
        warningToken = true;

      ParsedWarning w = classifyLine(l, isFound, isWarning);
      if (w == null)
        continue;

      MutableAgg a = agg.computeIfAbsent(w.code(), k -> new MutableAgg(w.code(), w.title(), w.severity()));
      a.occurrences += 1;
      if (a.sampleLine == null)
        a.sampleLine = w.sampleLine();
    }

    List<ParsedWarning> warnings = new ArrayList<>();
    for (MutableAgg a : agg.values()) {
      warnings.add(new ParsedWarning(a.code, a.title, a.severity, a.occurrences, a.sampleLine));
    }

    ScanStatus status;
    if (stderr != null && !stderr.isBlank()) {
      // If sudo fails (exit 1) you'll usually see something like: "sudo: a password
      // is required".
      // We keep ERROR for any non-empty stderr, because it’s safer for a dashboard.
      status = ScanStatus.ERROR;
    } else if (foundToken) {
      status = ScanStatus.FOUND;
    } else if (warningToken || !warnings.isEmpty()) {
      status = ScanStatus.WARNINGS;
    } else {
      status = ScanStatus.CLEAN;
    }

    return new ParsedScan(status, filesChecked, warnings);
  }

  private static Integer parseFilesChecked(String text) {
    Matcher m = FILES_CHECKED.matcher(text);
    if (!m.find())
      return null;
    try {
      return Integer.parseInt(m.group(1));
    } catch (NumberFormatException e) {
      return null;
    }
  }

  private static ParsedWarning classifyLine(String line, boolean isFound, boolean isWarning) {
    if (!(isFound || isWarning))
      return null;

    if (isFound) {
      return new ParsedWarning("RKHTR_FOUND", "Potential rootkit found", (short) 5, 1, line);
    }

    // Heuristics for better grouping (extend over time).
    String lower = line.toLowerCase(Locale.ROOT);
    if (lower.contains("ssh")) {
      return new ParsedWarning("SSH_CONFIG_WARNING", "SSH configuration warning", (short) 3, 1, line);
    }
    if (lower.contains("file properties") || (lower.contains("file") && lower.contains("changed"))) {
      return new ParsedWarning("FILE_PROPERTIES", "File properties changed", (short) 4, 1, line);
    }
    if (lower.contains("hidden file") || lower.contains("hidden files")) {
      return new ParsedWarning("HIDDEN_FILES", "Hidden files detected", (short) 4, 1, line);
    }
    if (lower.contains("suspicious") && lower.contains("file")) {
      return new ParsedWarning("SUSPICIOUS_FILES", "Suspicious files detected", (short) 4, 1, line);
    }

    return new ParsedWarning("RKHTR_GENERAL_WARNING", "General rkhunter warning", (short) 3, 1, line);
  }

  private static final class MutableAgg {
    final String code;
    final String title;
    final short severity;
    int occurrences = 0;
    String sampleLine;

    MutableAgg(String code, String title, short severity) {
      this.code = code;
      this.title = title;
      this.severity = severity;
    }
  }
}
