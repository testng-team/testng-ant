package org.testng.ant.samples.broken;

import org.testng.IExecutionListener;

/** Fails after the reports. */
public class LateFailureListener implements IExecutionListener {

  @Override
  public void onExecutionFinish() {
    throw new IllegalStateException("too late");
  }
}
