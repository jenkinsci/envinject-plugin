package org.jenkinsci.plugins.envinject.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.jvnet.hudson.test.Issue;

@Issue("JENKINS-23666")
class PropertiesVariablesRetrieverTest {

    // The build runs with the module directory as working directory, so pom.xml resolves there.
    private static final String IN_WORKING_DIR = "pom.xml";

    @Test
    void workspaceFileWinsOverWorkingDirectory(@TempDir Path workspace) throws Exception {
        File inWorkspace = Files.writeString(workspace.resolve(IN_WORKING_DIR), "A=b").toFile();

        assertEquals(inWorkspace, PropertiesVariablesRetriever.getFile(workspace.toFile(), IN_WORKING_DIR));
    }

    @Test
    void fallsBackToWorkingDirectory(@TempDir Path workspace) {
        File found = PropertiesVariablesRetriever.getFile(workspace.toFile(), IN_WORKING_DIR);

        assertEquals(new File(IN_WORKING_DIR), found);
    }

    @Test
    void absolutePathIsUsedAsIs(@TempDir Path workspace, @TempDir Path elsewhere) throws Exception {
        File file = Files.writeString(elsewhere.resolve("env.properties"), "A=b").toFile();

        assertEquals(file, PropertiesVariablesRetriever.getFile(workspace.toFile(), file.getAbsolutePath()));
    }

    @Test
    void missingFileIsNull(@TempDir Path workspace) {
        assertNull(PropertiesVariablesRetriever.getFile(workspace.toFile(), "does-not-exist.properties"));
        assertNull(PropertiesVariablesRetriever.getFile(null, "does-not-exist.properties"));
    }
}
