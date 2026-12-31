package org.testng.ant.samples.effects;

import java.util.List;
import org.jspecify.annotations.Nullable;
import org.testng.IReporter;
import org.testng.ISuite;
import org.testng.xml.XmlSuite;

public class LabelReporter implements IReporter {

  private @Nullable String label;
  private boolean enabled;

  public void setLabel(String label) {
    this.label = label;
  }

  public void setEnabled(boolean enabled) {
    this.enabled = enabled;
  }

  @Override
  public void generateReport(
      List<XmlSuite> xmlSuites, List<ISuite> suites, String outputDirectory) {
    System.out.println("reporter label=" + label + " enabled=" + enabled);
  }
}
