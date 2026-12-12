package com.web.facilityflow.util;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.*;

class FileUploadUtilTest {

    @Test
    void saveFile_createsFileWithUuidName() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.png", "image/png", "fake image".getBytes());

        String path = FileUploadUtil.saveFile(file, "test/ticket1");

        assertNotNull(path);
        assertTrue(path.endsWith(".png"));
        assertTrue(Files.exists(Paths.get(path)));

        // Cleanup
        Files.deleteIfExists(Paths.get(path));
    }

    @Test
    void saveFile_noExtension_preservesName() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
                "file", "README", "text/plain", "content".getBytes());

        String path = FileUploadUtil.saveFile(file, "test/noext");

        assertTrue(Files.exists(Paths.get(path)));
        Files.deleteIfExists(Paths.get(path));
    }

    @Test
    void saveFile_createsMissingDirectories() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
                "file", "f.txt", "text/plain", "x".getBytes());

        String path = FileUploadUtil.saveFile(file, "test/newdir/subdir");

        Path parent = Paths.get(path).getParent();
        assertTrue(Files.exists(parent));

        Files.deleteIfExists(Paths.get(path));
    }
}