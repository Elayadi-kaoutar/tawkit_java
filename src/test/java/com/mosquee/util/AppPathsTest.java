package com.mosquee.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class AppPathsTest {

    @TempDir
    Path dir;

    @Test
    void shouldKeepAnExistingDatabaseThenPreferTheJarDirectory() throws IOException {
        Path cwd = Files.createDirectory(dir.resolve("cwd"));
        Path jar = Files.createDirectory(dir.resolve("jar"));
        assertEquals(jar, AppPaths.resolveHome(null, cwd, jar));
        assertEquals(cwd, AppPaths.resolveHome(null, cwd, null));
        Files.createFile(cwd.resolve("mosquee.db"));
        assertEquals(cwd, AppPaths.resolveHome(null, cwd, jar));
        assertEquals(dir, AppPaths.resolveHome(dir.toString(), cwd, jar));
    }
}
