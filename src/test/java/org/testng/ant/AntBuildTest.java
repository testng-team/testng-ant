package org.testng.ant;

import java.io.IOException;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

/**
 * Gives each test method a new project. TestNG does not know the rules of JUnit, so this class does
 * what they do before and after a test.
 */
abstract class AntBuildTest {

  private final String buildFile;
  protected AntBuild build;

  AntBuildTest(String buildFile) {
    this.buildFile = buildFile;
  }

  @BeforeMethod
  public void createBuild() throws IOException {
    build = new AntBuild(buildFile);
  }

  /** The log of a failed test goes to {@code target/ant-logs}. */
  @AfterMethod(alwaysRun = true)
  @SuppressWarnings("NullAway") // There is no build between two tests, or if createBuild failed.
  public void deleteBuild(ITestResult result) throws IOException {
    if (build == null) {
      return;
    }
    try {
      if (!result.isSuccess()) {
        build.saveLog(getClass().getSimpleName() + "." + result.getName());
      }
    } finally {
      build.delete();
      build = null;
    }
  }
}
