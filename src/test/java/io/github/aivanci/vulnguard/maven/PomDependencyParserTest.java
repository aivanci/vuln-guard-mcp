package io.github.aivanci.vulnguard.maven;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PomDependencyParserTest {

    private final PomDependencyParser parser = new PomDependencyParser();

    @Test
    void resolvesLiteralAndPropertyVersions() {
        String pom = """
                <project xmlns="http://maven.apache.org/POM/4.0.0">
                  <groupId>com.example</groupId>
                  <artifactId>demo</artifactId>
                  <version>1.4.0</version>
                  <properties>
                    <guava.version>33.0.0-jre</guava.version>
                  </properties>
                  <dependencies>
                    <dependency>
                      <groupId>org.springframework</groupId>
                      <artifactId>spring-web</artifactId>
                      <version>6.1.2</version>
                    </dependency>
                    <dependency>
                      <groupId>com.google.guava</groupId>
                      <artifactId>guava</artifactId>
                      <version>${guava.version}</version>
                      <scope>test</scope>
                    </dependency>
                    <dependency>
                      <groupId>${project.groupId}</groupId>
                      <artifactId>demo-api</artifactId>
                      <version>${project.version}</version>
                    </dependency>
                  </dependencies>
                </project>
                """;

        PomDependencies result = parser.parse(pom);

        assertThat(result.resolved()).containsExactly(
                new MavenDependency("org.springframework", "spring-web", "6.1.2", "compile"),
                new MavenDependency("com.google.guava", "guava", "33.0.0-jre", "test"),
                new MavenDependency("com.example", "demo-api", "1.4.0", "compile"));
        assertThat(result.unresolved()).isEmpty();
    }

    @Test
    void usesParentVersionForProjectVersion() {
        String pom = """
                <project>
                  <parent>
                    <groupId>com.example</groupId>
                    <artifactId>parent</artifactId>
                    <version>2.0.0</version>
                  </parent>
                  <artifactId>child</artifactId>
                  <dependencies>
                    <dependency>
                      <groupId>com.example</groupId>
                      <artifactId>sibling</artifactId>
                      <version>${project.version}</version>
                    </dependency>
                  </dependencies>
                </project>
                """;

        PomDependencies result = parser.parse(pom);

        assertThat(result.resolved()).extracting(MavenDependency::version).containsExactly("2.0.0");
    }

    @Test
    void reportsDependenciesWithoutKnownVersionAsUnresolved() {
        String pom = """
                <project>
                  <dependencies>
                    <dependency>
                      <groupId>org.springframework.boot</groupId>
                      <artifactId>spring-boot-starter-web</artifactId>
                    </dependency>
                    <dependency>
                      <groupId>org.yaml</groupId>
                      <artifactId>snakeyaml</artifactId>
                      <version>${snakeyaml.version}</version>
                    </dependency>
                  </dependencies>
                </project>
                """;

        PomDependencies result = parser.parse(pom);

        assertThat(result.resolved()).isEmpty();
        assertThat(result.unresolved()).containsExactly(
                new UnresolvedDependency("org.springframework.boot", "spring-boot-starter-web",
                        "version managed by a parent POM or BOM"),
                new UnresolvedDependency("org.yaml", "snakeyaml",
                        "property not defined in this POM: ${snakeyaml.version}"));
    }

    @Test
    void ignoresDependencyManagementAndPluginDependencies() {
        String pom = """
                <project>
                  <dependencyManagement>
                    <dependencies>
                      <dependency>
                        <groupId>managed</groupId>
                        <artifactId>bom</artifactId>
                        <version>1.0</version>
                      </dependency>
                    </dependencies>
                  </dependencyManagement>
                  <build>
                    <plugins>
                      <plugin>
                        <artifactId>some-plugin</artifactId>
                        <dependencies>
                          <dependency>
                            <groupId>plugin</groupId>
                            <artifactId>dep</artifactId>
                            <version>1.0</version>
                          </dependency>
                        </dependencies>
                      </plugin>
                    </plugins>
                  </build>
                </project>
                """;

        PomDependencies result = parser.parse(pom);

        assertThat(result.resolved()).isEmpty();
        assertThat(result.unresolved()).isEmpty();
    }

    @Test
    void rejectsDoctypeToPreventXxe() {
        String pom = """
                <?xml version="1.0"?>
                <!DOCTYPE project [ <!ENTITY xxe SYSTEM "file:///etc/passwd"> ]>
                <project><artifactId>&xxe;</artifactId></project>
                """;

        assertThatThrownBy(() -> parser.parse(pom))
                .isInstanceOf(InvalidPomException.class)
                .hasMessageContaining("DOCTYPE");
    }

    @Test
    void rejectsMalformedXml() {
        assertThatThrownBy(() -> parser.parse("<project><dependencies>"))
                .isInstanceOf(InvalidPomException.class);
    }
}
