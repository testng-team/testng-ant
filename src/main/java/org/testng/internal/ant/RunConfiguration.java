package org.testng.internal.ant;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * What the task asks TestNG to run. A value is null, or an empty list, when the task does not set
 * it.
 *
 * <p>To add an option, add it here, in {@link RunConfigurationCodec}, in {@link TestNGConfigurer}
 * and in {@link CommandLine}.
 */
public final class RunConfiguration {

  private @Nullable Boolean skipFailedInvocationCounts;
  private @Nullable Integer verbose;
  private @Nullable Boolean useDefaultListeners;
  private @Nullable String outputDirectory;
  private @Nullable String testJar;
  private @Nullable String xmlPathInJar;
  private @Nullable String groups;
  private @Nullable String excludedGroups;
  private List<String> classes = Collections.emptyList();
  private List<String> listeners = Collections.emptyList();
  private List<String> methodSelectors = Collections.emptyList();
  private @Nullable String objectFactory;
  private @Nullable String testRunnerFactory;
  private @Nullable String parallel;
  private @Nullable String configFailurePolicy;
  private @Nullable Boolean randomizeSuites;
  private @Nullable String threadCount;
  private @Nullable String dataProviderThreadCount;
  private @Nullable Integer suiteThreadPoolSize;
  private @Nullable String suiteName;
  private @Nullable String testName;
  private List<String> testNames = Collections.emptyList();
  private @Nullable Boolean ignoreMissedTestNames;
  private List<String> methods = Collections.emptyList();
  private List<String> reporters = Collections.emptyList();
  private List<String> suiteFiles = Collections.emptyList();

  /** Null keeps the value of each suite file. False replaces it, as true does. */
  public @Nullable Boolean getSkipFailedInvocationCounts() {
    return skipFailedInvocationCounts;
  }

  public void setSkipFailedInvocationCounts(@Nullable Boolean skipFailedInvocationCounts) {
    this.skipFailedInvocationCounts = skipFailedInvocationCounts;
  }

  public @Nullable Integer getVerbose() {
    return verbose;
  }

  public void setVerbose(@Nullable Integer verbose) {
    this.verbose = verbose;
  }

  public @Nullable Boolean getUseDefaultListeners() {
    return useDefaultListeners;
  }

  public void setUseDefaultListeners(@Nullable Boolean useDefaultListeners) {
    this.useDefaultListeners = useDefaultListeners;
  }

  public @Nullable String getOutputDirectory() {
    return outputDirectory;
  }

  public void setOutputDirectory(@Nullable String outputDirectory) {
    this.outputDirectory = outputDirectory;
  }

  public @Nullable String getTestJar() {
    return testJar;
  }

  public void setTestJar(@Nullable String testJar) {
    this.testJar = testJar;
  }

  public @Nullable String getXmlPathInJar() {
    return xmlPathInJar;
  }

  public void setXmlPathInJar(@Nullable String xmlPathInJar) {
    this.xmlPathInJar = xmlPathInJar;
  }

  /** Separated by commas, as in the public API of TestNG. */
  public @Nullable String getGroups() {
    return groups;
  }

  public void setGroups(@Nullable String groups) {
    this.groups = groups;
  }

  /** Separated by commas, as in the public API of TestNG. */
  public @Nullable String getExcludedGroups() {
    return excludedGroups;
  }

  public void setExcludedGroups(@Nullable String excludedGroups) {
    this.excludedGroups = excludedGroups;
  }

  /** The names of the classes, or the paths of those that the task did not find. */
  public List<String> getClasses() {
    return classes;
  }

  public void setClasses(List<String> classes) {
    this.classes = copy(classes);
  }

  public List<String> getListeners() {
    return listeners;
  }

  public void setListeners(List<String> listeners) {
    this.listeners = copy(listeners);
  }

  /** Each one with its priority, for example {@code org.example.Selector:1}. */
  public List<String> getMethodSelectors() {
    return methodSelectors;
  }

  public void setMethodSelectors(List<String> methodSelectors) {
    this.methodSelectors = copy(methodSelectors);
  }

  public @Nullable String getObjectFactory() {
    return objectFactory;
  }

  public void setObjectFactory(@Nullable String objectFactory) {
    this.objectFactory = objectFactory;
  }

  public @Nullable String getTestRunnerFactory() {
    return testRunnerFactory;
  }

  public void setTestRunnerFactory(@Nullable String testRunnerFactory) {
    this.testRunnerFactory = testRunnerFactory;
  }

  public @Nullable String getParallel() {
    return parallel;
  }

  public void setParallel(@Nullable String parallel) {
    this.parallel = parallel;
  }

  public @Nullable String getConfigFailurePolicy() {
    return configFailurePolicy;
  }

  public void setConfigFailurePolicy(@Nullable String configFailurePolicy) {
    this.configFailurePolicy = configFailurePolicy;
  }

  public @Nullable Boolean getRandomizeSuites() {
    return randomizeSuites;
  }

  public void setRandomizeSuites(@Nullable Boolean randomizeSuites) {
    this.randomizeSuites = randomizeSuites;
  }

  /** The value of the attribute. The launcher reads the number, so a wrong one is a failed run. */
  public @Nullable String getThreadCount() {
    return threadCount;
  }

  public void setThreadCount(@Nullable String threadCount) {
    this.threadCount = threadCount;
  }

  /** See {@link #getThreadCount()}. */
  public @Nullable String getDataProviderThreadCount() {
    return dataProviderThreadCount;
  }

  public void setDataProviderThreadCount(@Nullable String dataProviderThreadCount) {
    this.dataProviderThreadCount = dataProviderThreadCount;
  }

  public @Nullable Integer getSuiteThreadPoolSize() {
    return suiteThreadPoolSize;
  }

  public void setSuiteThreadPoolSize(@Nullable Integer suiteThreadPoolSize) {
    this.suiteThreadPoolSize = suiteThreadPoolSize;
  }

  public @Nullable String getSuiteName() {
    return suiteName;
  }

  public void setSuiteName(@Nullable String suiteName) {
    this.suiteName = suiteName;
  }

  public @Nullable String getTestName() {
    return testName;
  }

  public void setTestName(@Nullable String testName) {
    this.testName = testName;
  }

  public List<String> getTestNames() {
    return testNames;
  }

  public void setTestNames(List<String> testNames) {
    this.testNames = copy(testNames);
  }

  public @Nullable Boolean getIgnoreMissedTestNames() {
    return ignoreMissedTestNames;
  }

  public void setIgnoreMissedTestNames(@Nullable Boolean ignoreMissedTestNames) {
    this.ignoreMissedTestNames = ignoreMissedTestNames;
  }

  public List<String> getMethods() {
    return methods;
  }

  public void setMethods(List<String> methods) {
    this.methods = copy(methods);
  }

  /** Each one as TestNG reads it, for example {@code org.example.Reporter:property=value}. */
  public List<String> getReporters() {
    return reporters;
  }

  public void setReporters(List<String> reporters) {
    this.reporters = copy(reporters);
  }

  /** The paths of the suite files. */
  public List<String> getSuiteFiles() {
    return suiteFiles;
  }

  public void setSuiteFiles(List<String> suiteFiles) {
    this.suiteFiles = copy(suiteFiles);
  }

  private static List<String> copy(List<String> values) {
    return Collections.unmodifiableList(new ArrayList<>(values));
  }
}
