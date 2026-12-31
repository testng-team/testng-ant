package org.testng.internal.ant;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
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

  private static volatile boolean completed;

  private TestNGLauncher() {}

  static void completed() {
    completed = true;
  }

  /**
   * Runs TestNG, and exits with its status, or with {@link #ABORTED}.
   *
   * @param args the arguments of the task, or {@code @} and the path of a file with one argument on
   *     each line.
   */
  public static void main(String[] args) {
    if (!hasSuiteName()) {
      // TestNG 5.1 and older exit with the status 0 when they do not know an option.
      Runtime.getRuntime().addShutdownHook(new Thread(TestNGLauncher::haltIfNotCompleted));
    }
    int status;
    try {
      status = run(readArgumentFiles(args));
    } catch (Throwable e) {
      e.printStackTrace();
      status = ABORTED;
    }
    System.exit(status);
  }

  /**
   * Runs TestNG in this JVM.
   *
   * @param args the arguments of the task.
   * @return the status of the run, or {@link #ABORTED}.
   */
  public static int run(List<String> args) {
    completed = false;
    Method privateMain = findPrivateMain();
    List<String> arguments = withListener(args, completionListener());
    if (!hasSuiteName()) {
      // The task always gives these options.
      removeOption(arguments, "-suitename");
      removeOption(arguments, "-testname");
    }
    TestNG testng =
        privateMain != null ? runCommandLine(privateMain, arguments) : runWithPublicApi(arguments);
    // The status does not tell: before 7.13, it is the one of a run without tests.
    return completed ? testng.getStatus() : ABORTED;
  }

  private static void haltIfNotCompleted() {
    if (!completed) {
      Runtime.getRuntime().halt(ABORTED);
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

  // Only the name: the class of the reporter cannot be loaded before TestNG 4.6.
  private static String completionListener() {
    try {
      Class.forName("org.testng.IReporter", false, TestNG.class.getClassLoader())
          .getMethod("generateReport", List.class, List.class, String.class);
      return "org.testng.internal.ant.CompletionReporter";
    } catch (ClassNotFoundException | NoSuchMethodException e) {
      return "org.testng.internal.ant.CompletionSuiteListener";
    }
  }

  // The option can be there only once.
  private static List<String> withListener(List<String> args, String listener) {
    List<String> result = new ArrayList<>(args);
    int option = result.indexOf("-listener");
    if (option >= 0 && option + 1 < result.size()) {
      result.set(option + 1, result.get(option + 1) + ";" + listener);
    } else {
      result.add(0, "-listener");
      result.add(1, listener);
    }
    return result;
  }

  private static TestNG runWithPublicApi(List<String> args) {
    TestNG testng = new TestNG();
    TestNGArguments.configure(testng, args);
    try {
      testng.run();
    } catch (TestNGException e) {
      // As the command line of TestNG does: this is a failed run.
      testng.reportRunFailure(e);
    }
    return testng;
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
