package org.testng.ant.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Collections;
import org.testng.annotations.Test;

public class RunProgressTest {

  @Test
  @SuppressWarnings("NullAway") // The reporter does not read the suite.
  public void keepsTheRunsApart() {
    RunProgress first = new RunProgress();
    RunProgress second = new RunProgress();
    CompletionReporter firstReporter = new CompletionReporter(first);
    CompletionReporter secondReporter = new CompletionReporter(second);

    firstReporter.onStart(null);
    secondReporter.onStart(null);
    secondReporter.onFinish(null);
    secondReporter.generateReport(Collections.emptyList(), Collections.emptyList(), "");
    assertThat(second.isCompleted()).isTrue();
    assertThat(first.isCompleted()).isFalse();

    // The reports are not enough: a suite did not finish.
    firstReporter.generateReport(Collections.emptyList(), Collections.emptyList(), "");
    assertThat(first.isCompleted()).isFalse();
    firstReporter.onFinish(null);
    assertThat(first.isCompleted()).isTrue();
  }
}
