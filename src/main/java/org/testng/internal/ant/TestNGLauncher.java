package org.testng.internal.ant;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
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
 * <p>The methods that only TestNG 7 has are called by reflection, so that this class links with both.
 */
public final class TestNGLauncher {

  private TestNGLauncher() {}

  /**
   * Runs TestNG, and exits with its status.
   *
   * @param args the arguments of the task, or {@code @} and the path of a file with one argument on
   *     each line.
   */
  public static void main(String[] args) throws Exception {
    Method main = findMethod("main", String[].class);
    if (main != null) {
      invoke(main, (Object) args);
      return;
    }
    int status;
    try {
      status = runWithPublicApi(readArgumentFiles(args));
    } catch (TestNGException e) {
      new TestNG(false).reportRunFailure(e);
      status = 1;
    }
    System.exit(status);
  }

  /**
   * Runs TestNG in this JVM.
   *
   * @param args the arguments of the task.
   * @return the status of the run.
   */
  public static int run(List<String> args) {
    Method privateMain = findMethod("privateMain", String[].class, ITestListener.class);
    if (privateMain != null) {
      return ((TestNG) invoke(privateMain, args.toArray(new String[0]), null)).getStatus();
    }
    return runWithPublicApi(args);
  }

  private static int runWithPublicApi(List<String> args) {
    TestNG testng = new TestNG();
    TestNGArguments.configure(testng, args);
    try {
      testng.run();
    } catch (TestNGException e) {
      // As the command line of TestNG does: this is a failed run.
      testng.reportRunFailure(e);
    }
    return testng.getStatus();
  }

  private static List<String> readArgumentFiles(String[] args) throws IOException {
    List<String> result = new ArrayList<>();
    for (String arg : args) {
      if (arg.startsWith("@")) {
        // The task writes this file with the default charset.
        result.addAll(Files.readAllLines(Paths.get(arg.substring(1)), Charset.defaultCharset()));
      } else {
        Collections.addAll(result, arg);
      }
    }
    return result;
  }

  private static Method findMethod(String name, Class<?>... parameterTypes) {
    try {
      return TestNG.class.getMethod(name, parameterTypes);
    } catch (NoSuchMethodException e) {
      return null;
    }
  }

  private static Object invoke(Method method, Object... args) {
    try {
      return method.invoke(null, args);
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
