package org.testng.ant;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.tools.ant.BuildFileRule;

/**
 * A new project of Ant for one test, with its own directory. The build files know this directory as
 * {@code ${output}}.
 */
final class AntBuild {

  // PrintingListener writes these lines.
  private static final Pattern RESULT = Pattern.compile("result (\\S+ \\S+) in ([^;]*);");

  private final BuildFileRule rule = new BuildFileRule();
  private final Path directory;
  private boolean hasRun;

  AntBuild(String buildFile) throws IOException {
    directory = Files.createTempDirectory(Files.createDirectories(Paths.get("target/ant")), "run ");
    try {
      rule.configureProject("src/test/resources/ant/" + buildFile);
      setProperty("output", directory.toAbsolutePath().toString());
    } catch (RuntimeException | Error e) {
      // Nobody else can delete the directory of a build that does not exist.
      TestFiles.delete(directory);
      throw e;
    }
  }

  void setProperty(String name, String value) {
    rule.getProject().setProperty(name, value);
  }

  String getProperty(String name) {
    return rule.getProject().getProperty(name);
  }

  void run(String target) {
    hasRun = true;
    rule.executeTarget(target);
  }

  Path directory() {
    return directory;
  }

  /**
   * The messages of the last target, of any level, and what it wrote in this JVM. There is nothing
   * between two messages. Empty before the first target, when the rule has no output.
   */
  String log() {
    return !hasRun ? "" : rule.getFullLog() + rule.getOutput() + rule.getError();
  }

  /**
   * The result of each method that ran in the last target, such as {@code Sample.method passed}.
   */
  List<String> results() {
    return results(1);
  }

  /** The suite and the test of each method that ran in the last target. */
  List<String> tests() {
    return results(2);
  }

  private List<String> results(int group) {
    List<String> results = new ArrayList<>();
    Matcher matcher = RESULT.matcher(log());
    while (matcher.find()) {
      results.add(matcher.group(group));
    }
    return results;
  }

  /** Two runs of the same method have different directories, so their logs have different names. */
  void saveLog(String name) throws IOException {
    Path logs = Files.createDirectories(Paths.get("target/ant-logs"));
    Files.write(
        logs.resolve(name + " " + directory.getFileName() + ".txt"),
        log().getBytes(StandardCharsets.UTF_8));
  }

  void delete() throws IOException {
    TestFiles.delete(directory);
  }
}
