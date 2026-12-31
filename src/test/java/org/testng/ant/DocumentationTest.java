package org.testng.ant;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.apache.tools.ant.IntrospectionHelper;
import org.apache.tools.ant.Task;
import org.testng.TestNGAntTask;
import org.testng.annotations.Test;

public class DocumentationTest {

  @Test
  public void describesEachAttribute() throws Exception {
    Set<String> attributes = new TreeSet<>(attributes(TestNGAntTask.class));
    attributes.removeAll(attributes(Task.class));
    // They do nothing, and have a paragraph and no row in a table.
    attributes.remove("mode");
    attributes.remove("junit");

    List<String> documented =
        Files.readAllLines(Paths.get("docs/index.md")).stream()
            .map(Pattern.compile("^\\| `(\\w+)` \\|.*")::matcher)
            .filter(Matcher::matches)
            .map(row -> row.group(1).toLowerCase(Locale.ROOT))
            .collect(Collectors.toList());

    assertThat(documented).containsExactlyInAnyOrderElementsOf(attributes);
  }

  private static Set<String> attributes(Class<?> type) {
    return new TreeSet<>(Collections.list(IntrospectionHelper.getHelper(type).getAttributes()));
  }
}
