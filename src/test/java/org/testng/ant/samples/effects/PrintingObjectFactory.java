package org.testng.ant.samples.effects;

import java.lang.reflect.Constructor;
import org.testng.ITestObjectFactory;

@SuppressWarnings("NullAway") // The default methods of TestNG return a nullable value.
public class PrintingObjectFactory implements ITestObjectFactory {

  @Override
  public <T> T newInstance(Class<T> type, Object... parameters) {
    System.out.println("factory creates " + type.getSimpleName());
    return ITestObjectFactory.super.newInstance(type, parameters);
  }

  @Override
  public <T> T newInstance(Constructor<T> constructor, Object... parameters) {
    System.out.println("factory creates " + constructor.getDeclaringClass().getSimpleName());
    return ITestObjectFactory.super.newInstance(constructor, parameters);
  }
}
