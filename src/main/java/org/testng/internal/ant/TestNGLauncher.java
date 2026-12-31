package org.testng.internal.ant;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.testng.ITestListener;
import org.testng.TestNG;
import org.testng.TestNGException;

/**
 * The main class of the JVM that the Ant task starts.
 *
 * <p>TestNG 7 has a command line, and this class calls it. TestNG 8 has none in {@code testng.jar},
 * so this class configures TestNG with its public API. See {@link TestNGArguments}.
 *
 * <p>The method that only TestNG 7 has is called by reflection, so that this class links with both.
 */
public final class TestNGLauncher {

  /**
   * The status when TestNG stopped before the end of the run, so it wrote no reports. TestNG itself
   * gives the status of a failed test, or of a run without tests.
   */
  public static final int ABORTED = 255;

  private static final List<String> NUMBERS =
      Arrays.asList(
          "-log", "-threadcount", "-dataproviderthreadcount", "-suitethreadpoolsize");

  /** The system property with the path of the file that gets the status of the run. */
  public static final String STATUS_FILE = "testng.ant.status.file";

  // The class of the listener gives these, because TestNG creates the instance from the name of the
  // class: before 6.10, its command line has no other way to take a reporter. The task gives each run
  // its own JVM or class loader, so each run has its own state.
  private static volatile boolean completed;
  private static final AtomicInteger STARTED_SUITES = new AtomicInteger();
  private static final AtomicInteger FINISHED_SUITES = new AtomicInteger();

  private TestNGLauncher() {}

  static void completed() {
    completed = true;
  }

  static void startedSuite() {
    STARTED_SUITES.incrementAndGet();
  }

  static void finishedSuite() {
    FINISHED_SUITES.incrementAndGet();
  }

  /**
   * Runs TestNG, writes the status to {@link #STATUS_FILE}, and exits with it.
   *
   * @param args the arguments of the task, or {@code @} and the path of a file with one argument on
   *     each line.
   */
  public static void main(String[] args) throws IOException {
    // Read it first: a test can change the system properties.
    String statusFile = System.getProperty(STATUS_FILE);
    int status = runOrAbort(readArgumentFiles(args), true);
    if (statusFile != null) {
      Files.write(
          Paths.get(statusFile), Integer.toString(status).getBytes(StandardCharsets.US_ASCII));
    }
    System.exit(status);
  }

  /**
   * Runs TestNG in the JVM of Ant. It must be the only run of this class loader.
   *
   * @param args the arguments of the task.
   * @return the status of the run, or {@link #ABORTED}.
   */
  public static int run(List<String> args) {
    return runOrAbort(args, false);
  }

  private static int runOrAbort(List<String> args, boolean ownJvm) {
    try {
      return runTestNG(args, ownJvm);
    } catch (VirtualMachineError e) {
      throw e;
    } catch (Throwable e) {
      e.printStackTrace();
      return ABORTED;
    }
  }

  private static int runTestNG(List<String> args, boolean ownJvm) {
    checkNumbers(args);
    Method privateMain = findPrivateMain();
    boolean reporter = hasReporter();
    // Only the name: the class of the reporter cannot be loaded before TestNG 4.6.
    List<String> arguments =
        withListener(
            args,
            "org.testng.internal.ant."
                + (reporter ? "CompletionReporter" : "CompletionSuiteListener"));
    if (!hasSuiteName()) {
      if (!ownJvm) {
        throw new TestNGException(
            "TestNG 5.1 and older can stop the JVM of Ant with the status 0. Use forkJvm=\"true\".");
      }
      // The task always gives these options.
      removeOption(arguments, "-suitename");
      removeOption(arguments, "-testname");
    }
    TestNG testng;
    if (privateMain != null) {
      testng = runCommandLine(privateMain, arguments);
    } else {
      testng = new TestNG();
      TestNGArguments.configure(testng, arguments);
      testng.run();
    }
    // The status does not tell: before 7.13, it is the one of a run without tests.
    return isCompleted(reporter, args) ? testng.getStatus() : ABORTED;
  }

  // The command line of TestNG 7 exits when a number is wrong, and this can be the JVM of Ant.
  private static void checkNumbers(List<String> args) {
    for (String option : NUMBERS) {
      int index = args.indexOf(option);
      if (index >= 0) {
        String value = args.get(index + 1);
        try {
          Integer.parseInt(value);
        } catch (NumberFormatException e) {
          throw new TestNGException("The option " + option + " needs a number: " + value);
        }
      }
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

  private static boolean isCompleted(boolean reporter, List<String> args) {
    if (!reporter) {
      return FINISHED_SUITES.get() >= countSuites(args);
    }
    // TestNG 5.14 also makes the reports when an exception stopped the thread of a suite.
    return completed && STARTED_SUITES.get() == FINISHED_SUITES.get();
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

  // Reads the file here and not in TestNG: the command line of TestNG 7 splits a line at the spaces.
  private static List<String> readArgumentFiles(String[] args) throws IOException {
    List<String> result = new ArrayList<>();
    for (String arg : args) {
      if (arg.startsWith("@")) {
        // The task writes this file with the default charset.
        result.addAll(Files.readAllLines(Paths.get(arg.substring(1)), Charset.defaultCharset()));
      } else {
        result.add(arg);
      }
    }
    return result;
  }

  private static Method findPrivateMain() {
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
      throw new TestNGException(cause);
    } catch (IllegalAccessException e) {
      throw new TestNGException(e);
    }
  }
}
