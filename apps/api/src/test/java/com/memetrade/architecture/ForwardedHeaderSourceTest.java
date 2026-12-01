package com.memetrade.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * 261201-mainnet-beta-launch U1 (SP-07, NFR3.5): ArchUnit does not see string literals, so this test reads the main
 * sources and checks that the forwarded-for header name (in any case) appears only in the client IP resolver.
 */
@Tag("u1")
class ForwardedHeaderSourceTest {

    private static final String HEADER = "x-forwarded-for";

    @Test
    void onlyTheClientIpResolverNamesTheHeader() {
        List<String> files = filesNamingTheHeader(Path.of("src", "main", "java"));

        assertThat(files).containsExactly("com/memetrade/identity/web/ClientIpResolver.java");
    }

    @Test
    void theScanFindsTheHeaderInAnyCaseAndInAnyFile(@TempDir Path root) throws IOException {
        Path pkg = Files.createDirectories(root.resolve("com/example"));
        Files.writeString(pkg.resolve("Reader.java"), "class Reader { String h = \"X-FORWARDED-FOR\"; }");
        Files.writeString(pkg.resolve("Other.java"), "class Other { String h = \"x-forwarded-for\"; }");
        Files.writeString(pkg.resolve("Clean.java"), "class Clean { String h = \"X-Request-Id\"; }");
        Files.writeString(pkg.resolve("notes.txt"), "X-Forwarded-For");

        assertThat(filesNamingTheHeader(root)).containsExactly("com/example/Other.java", "com/example/Reader.java");
    }

    @Test
    void anEmptyTreeHasNoFile(@TempDir Path root) {
        assertThat(filesNamingTheHeader(root)).isEmpty();
    }

    /** The {@code .java} files under {@code root} that name the header, relative to it with {@code /}, sorted. */
    static List<String> filesNamingTheHeader(Path root) {
        try (Stream<Path> files = Files.walk(root)) {
            return files.filter(path -> path.toString().endsWith(".java"))
                    .filter(ForwardedHeaderSourceTest::namesTheHeader)
                    .map(path -> root.relativize(path).toString().replace('\\', '/'))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read the sources under " + root, e);
        }
    }

    private static boolean namesTheHeader(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8)
                    .toLowerCase(Locale.ROOT)
                    .contains(HEADER);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read " + file, e);
        }
    }
}
