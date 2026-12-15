package com.agriconnect.architecture;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Requirement 12.4: the domain packages contain no Spring or JPA imports. Checked on every build. */
class DomainPurityTest {

    private static final Path MAIN_SOURCES = Path.of("src/main/java");
    private static final List<String> FORBIDDEN = List.of("import org.springframework", "import jakarta.persistence",
            "import org.hibernate");

    @Test
    void domainPackagesHaveNoFrameworkImports() throws IOException {
        List<String> violations;
        try (Stream<Path> files = Files.walk(MAIN_SOURCES)) {
            violations = files
                    .filter(path -> path.toString().replace('\\', '/').contains("/domain/"))
                    .filter(path -> path.toString().endsWith(".java"))
                    .filter(DomainPurityTest::importsFramework)
                    .map(Path::toString)
                    .toList();
        }
        assertTrue(violations.isEmpty(), "Framework imports found in domain classes: " + violations);
    }

    private static boolean importsFramework(Path file) {
        try {
            return Files.readAllLines(file).stream().anyMatch(line -> FORBIDDEN.stream().anyMatch(line::startsWith));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
