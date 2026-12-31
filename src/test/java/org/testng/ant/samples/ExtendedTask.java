package org.testng.ant.samples;

import java.util.List;
import org.testng.TestNGAntTask;
import org.testng.ant.internal.AntReporterConfig;

/**
 * A subclass that changes the arguments and sees the reporters, as existing extensions of the task
 * do.
 */
public class ExtendedTask extends TestNGAntTask {

  private String options = "";

  public void setOptions(String options) {
    this.options = options;
  }

  @Override
  protected List<String> createArguments() {
    List<String> arguments = super.createArguments();
    for (String option : options.split(" ", -1)) {
      arguments.add(0, option);
    }
    return arguments;
  }

  @Override
  public void addConfiguredReporter(AntReporterConfig reporter) {
    log("The subclass got the reporter " + reporter.serialize());
    super.addConfiguredReporter(reporter);
  }
}
