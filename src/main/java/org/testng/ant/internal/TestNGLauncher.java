package org.testng.ant.internal;

import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.function.IntSupplier;
import org.jspecify.annotations.Nullable;
import org.testng.ITestListener;
import org.testng.TestNG;
import org.testng.TestNGException;

/**
 * The main class of the JVM that the Ant task starts.
 *
 * <p>From 7.13, {@link TestNGConfigurer} gives the configuration to TestNG with its public API. The
 * older versions do not have all the setters, so {@link CommandLine} writes the arguments of their
 * command line. TestNG 8 has no command line in {@code testng.jar}.
 *
 * <p>This class must link with each version, so it calls by reflection what some of them do not
 * have.
 */
public final class TestNGLauncher {

  /**
   * The status when TestNG stopped before the end of the run, so it wrote no reports. TestNG itself
   * gives the status of a failed test, or of a run without tests.
   */
  public static final int ABORTED = 255;

  /** The system property with the path of the file that gets the status of the run. */
  public static final String STATUS_FILE = "testng.ant.status.file";

  private TestNGLauncher() {}

  /**
   * Runs TestNG, writes the status to {@link #STATUS_FILE}, and exits with it.
   *
   * @param args the path of a file with the properties of a {@link RunConfiguration}, or {@code @}
   *     and the path of a file with one argument on each line. Both are in UTF-8.
   */
  public static void main(String[] args) throws IOException {
    // Read it first: a test can change the system properties.
    String statusFile = System.getProperty(STATUS_FILE);
    int status;
    if (args[0].startsWith("@")) {
      List<String> arguments =
          Files.readAllLines(Paths.get(args[0].substring(1)), StandardCharsets.UTF_8);
      status = runOrAbort(() -> runArguments(arguments));
    } else {
      Properties properties = new Properties();
      try (Reader reader = Files.newBufferedReader(Paths.get(args[0]), StandardCharsets.UTF_8)) {
        properties.load(reader);
      }
      status = runOrAbort(() -> runConfiguration(RunConfigurationCodec.decode(properties)));
    }
    if (statusFile != null) {
      Files.write(
          Paths.get(statusFile), Integer.toString(status).getBytes(StandardCharsets.US_ASCII));
    }
    System.exit(status);
  }

  /**
   * Runs TestNG in the JVM of Ant.
   *
   * @param properties the properties of a {@link RunConfiguration}.
   * @return the status of the run, or {@link #ABORTED}.
   */
  public static int run(Properties properties) {
    return runOrAbort(() -> {
      checkThatAntIsSafe();
      return runConfiguration(RunConfigurationCodec.decode(properties));
    });
  }

  /** Like {@link #run(Properties)}, with the arguments of a subclass of the task. */
  public static int run(List<String> args) {
    return runOrAbort(() -> {
      checkThatAntIsSafe();
      return runArguments(args);
    });
  }

  private static int runOrAbort(IntSupplier run) {
    try {
      return run.getAsInt();
    } catch (VirtualMachineError e) {
      throw e;
    } catch (Throwable e) {
      e.printStackTrace();
      return ABORTED;
    }
  }

  private static int runConfiguration(RunConfiguration configuration) {
    if (hasAllSetters()) {
      return runWithSetters(configuration);
    }
    Method privateMain = findPrivateMain();
    if (privateMain == null) {
      throw unknownTestNG();
    }
    return runWithCommandLine(privateMain, CommandLine.write(configuration));
  }

  /** TestNG 7 reads the arguments, so a subclass of the task can use all its options. */
  private static int runArguments(List<String> args) {
    Method privateMain = findPrivateMain();
    if (privateMain != null) {
      return runWithCommandLine(privateMain, args);
    }
    if (!hasAllSetters()) {
      throw unknownTestNG();
    }
    return runWithSetters(CommandLine.read(args, Thread.currentThread().getContextClassLoader()));
  }

  private static TestNGException unknownTestNG() {
    return new TestNGException(
        "This TestNG has neither the method setCommandLineMethods(List) of TestNG 7.13 and higher,"
            + " nor the command line of the older versions. Check that the class path of the tests"
            + " has one complete TestNG, of a version that testng-ant knows.");
  }

  private static int runWithSetters(RunConfiguration configuration) {
    RunProgress progress = new RunProgress();
    TestNG testng = TestNGConfigurer.run(configuration, progress);
    return progress.isCompleted() ? testng.getStatus() : ABORTED;
  }

  private static int runWithCommandLine(Method privateMain, List<String> args) {
    boolean reporter = hasReporter();
    // Only the name: the class of the reporter cannot be loaded before TestNG 4.6.
    List<String> arguments =
        withListener(
            args,
            "org.testng.ant.internal."
                + (reporter ? "CompletionReporter" : "CompletionSuiteListener"));
    if (!hasSuiteName()) {
      // The task always gives these options.
      removeOption(arguments, "-suitename");
      removeOption(arguments, "-testname");
    }
    TestNG testng = runCommandLine(privateMain, arguments);
    // The status does not tell: before 7.13, it is the one of a run without tests.
    RunProgress progress = RunProgress.COMMAND_LINE;
    boolean isCompleted =
        reporter ? progress.isCompleted() : progress.getFinishedSuites() >= countSuites(args);
    return isCompleted ? testng.getStatus() : ABORTED;
  }

  // Before 7.13, a wrong option can make the command line of TestNG call System.exit.
  private static void checkThatAntIsSafe() {
    if (!hasAllSetters() && findPrivateMain() != null) {
      throw new TestNGException(
          "TestNG 7.12 and older can stop the JVM of Ant. Use forkJvm=\"true\", or TestNG 7.13 or higher.");
    }
  }

  // TestNG 7.13 added the last setter that TestNGConfigurer needs.
  private static boolean hasAllSetters() {
    try {
      TestNG.class.getMethod("setCommandLineMethods", List.class);
      return true;
    } catch (NoSuchMethodException e) {
      return false;
    }
  }

  // TestNG 5.5 added the options for the name of the suite and of the test.
  private static boolean hasSuiteName() {
    try {
      TestNG.class.getMethod("setDefaultSuiteName", String.class);
      return true;
    } catch (NoSuchMethodException e) {
      return false;
    }
  }

  private static void removeOption(List<String> arguments, String name) {
    int option = arguments.indexOf(name);
    if (option >= 0) {
      arguments.subList(option, option + 2).clear();
    }
  }

  // TestNG 4.4 has no reporters, and TestNG 4.6.1 has another method.
  private static boolean hasReporter() {
    try {
      Class.forName("org.testng.IReporter", false, TestNG.class.getClassLoader())
          .getMethod("generateReport", List.class, List.class, String.class);
      return true;
    } catch (ClassNotFoundException | NoSuchMethodException e) {
      return false;
    }
  }

  // The task gives the suite files after all the options. Without them, TestNG makes one suite.
  private static int countSuites(List<String> args) {
    int count = 0;
    while (count < args.size() && args.get(args.size() - 1 - count).endsWith(".xml")) {
      count++;
    }
    return Math.max(1, count);
  }

  // The option can be there only once.
  private static List<String> withListener(List<String> args, String listener) {
    List<String> result = new ArrayList<>(args);
    int option = result.indexOf("-listener");
    if (option >= 0 && option + 1 < result.size()) {
      // The first one: an exception of another listener must not hide the start of a suite.
      result.set(option + 1, listener + ";" + result.get(option + 1));
    } else {
      result.add(0, "-listener");
      result.add(1, listener);
    }
    return result;
  }

  private static @Nullable Method findPrivateMain() {
    try {
      return TestNG.class.getMethod("privateMain", String[].class, ITestListener.class);
    } catch (NoSuchMethodException e) {
      return null;
    }
  }

  private static TestNG runCommandLine(Method privateMain, List<String> args) {
    try {
      return (TestNG) privateMain.invoke(null, args.toArray(new String[0]), null);
    } catch (InvocationTargetException e) {
      Throwable cause = e.getCause();
      if (cause instanceof RuntimeException) {
        throw (RuntimeException) cause;
      }
      if (cause instanceof Error) {
        throw (Error) cause;
      }
      throw new TestNGException(cause == null ? e : cause);
    } catch (IllegalAccessException e) {
      throw new TestNGException(e);
    }
  }
}
