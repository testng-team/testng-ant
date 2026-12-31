package org.testng.ant.samples.effects;

/** A main class for the attribute suiteRunnerClass. */
public final class PrintingRunner {

  private PrintingRunner() {}

  public static void main(String[] args) {
    System.out.println("custom runner, file=" + args[0].startsWith("@"));
    System.exit(2);
  }
}
