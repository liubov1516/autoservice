package com.example.autoservice.batch;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class ImportFileResolverTest {

    @TempDir
    Path base;

    private ImportFileResolver resolver;

    @BeforeEach
    void setUp() throws IOException {
        Files.writeString(base.resolve("parts.csv"), "sku,name,price,quantity\n");
        Files.writeString(base.resolve("my parts-2026.12.csv"), "sku,name,price,quantity\n");
        resolver = new ImportFileResolver(base);
    }

    @Test
    void plainFileNameInsideImportDirectoryIsAccepted() throws IOException {
        assertThat(resolver.resolve("parts.csv"))
                .isEqualTo(base.resolve("parts.csv").toRealPath());

        assertThat(resolver.resolve("  my parts-2026.12.csv ").getFileName().toString())
                .isEqualTo("my parts-2026.12.csv");
    }

    @Test
    void pathTraversalAttemptsAreRejected() {
        String[] attacks = {
                "../parts.csv", "..\\parts.csv", "../../etc/passwd.csv", "a/../../parts.csv",
                "..%2f..%2fsecret.csv", "....//secret.csv", "sub/parts.csv", "sub\\parts.csv",
                "/etc/passwd.csv", "\\windows\\system32\\x.csv", "C:\\secret.csv", "C:secret.csv",
                "parts.csv\0.txt", "parts\0.csv", "~/parts.csv", "parts.csv/..", ".."
        };
        for (String attack : attacks) {
            assertThatThrownBy(() -> resolver.resolve(attack))
                    .as("ім'я '%s' має бути відхилене", attack.replace("\0", "\\0"))
                    .isInstanceOf(InvalidImportFileException.class);
        }
    }

    @Test
    void absolutePathToExistingFileIsRejected() {
        assertThatThrownBy(() -> resolver.resolve(base.resolve("parts.csv").toString()))
                .isInstanceOf(InvalidImportFileException.class);
    }

    @Test
    void onlyCsvExtensionIsAllowed() throws IOException {
        Files.writeString(base.resolve("data.txt"), "x");
        assertThatThrownBy(() -> resolver.resolve("data.txt")).isInstanceOf(InvalidImportFileException.class);
        assertThatThrownBy(() -> resolver.resolve("parts")).isInstanceOf(InvalidImportFileException.class);
    }

    @Test
    void blankOrNullNameIsRejected() {
        assertThatThrownBy(() -> resolver.resolve(null)).isInstanceOf(InvalidImportFileException.class);
        assertThatThrownBy(() -> resolver.resolve("   ")).isInstanceOf(InvalidImportFileException.class);
    }

    @Test
    void safeButMissingFileIsReportedAsNotFound() {
        assertThatThrownBy(() -> resolver.resolve("missing.csv")).isInstanceOf(ImportFileNotFoundException.class);
    }

    @Test
    void directoryNamedLikeCsvIsRejected() throws IOException {
        Files.createDirectory(base.resolve("folder.csv"));
        assertThatThrownBy(() -> resolver.resolve("folder.csv")).isInstanceOf(InvalidImportFileException.class);
    }

    @Test
    void symlinkPointingOutsideImportDirectoryIsRejected(@TempDir Path outside) throws IOException {
        Path secret = Files.writeString(outside.resolve("secret.csv"), "sku,name,price,quantity\n");
        try {
            Files.createSymbolicLink(base.resolve("link.csv"), secret);
        } catch (UnsupportedOperationException | IOException | SecurityException e) {
            assumeTrue(false, "символічні посилання недоступні в цьому середовищі");
        }
        assertThatThrownBy(() -> resolver.resolve("link.csv")).isInstanceOf(InvalidImportFileException.class);
    }

    @Test
    void sha256DependsOnContentOnly() throws IOException {
        Path a = Files.writeString(base.resolve("a.csv"), "same");
        Path b = Files.writeString(base.resolve("b.csv"), "same");
        Path c = Files.writeString(base.resolve("c.csv"), "different");

        assertThat(resolver.sha256(a)).isEqualTo(resolver.sha256(b)).isNotEqualTo(resolver.sha256(c)).hasSize(64);
    }
}
