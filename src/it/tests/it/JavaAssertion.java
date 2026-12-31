package it;

import java.io.IOException;
import org.testng.annotations.Test;

/** Fails only if the JVM checks the assertions of Java. */
public class JavaAssertion {

  @Test
  public void asserts() throws IOException {
    Outcomes.ran("asserts");
    assert false : "expected";
  }
}
