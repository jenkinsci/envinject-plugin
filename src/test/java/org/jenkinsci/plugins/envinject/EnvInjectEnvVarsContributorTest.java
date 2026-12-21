package org.jenkinsci.plugins.envinject;

import hudson.EnvVars;
import hudson.model.FreeStyleProject;
import hudson.model.TaskListener;
import hudson.slaves.EnvironmentVariablesNodeProperty;
import hudson.util.StreamTaskListener;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.jvnet.hudson.test.Issue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SuppressWarnings("rawtypes")
@WithJenkins
class EnvInjectEnvVarsContributorTest {

    private JenkinsRule jenkins;

    @BeforeEach
    void setUp(JenkinsRule rule) {
        jenkins = rule;
    }

    @Test
    void envVarsJob() throws Exception {
        FreeStyleProject project = jenkins.createFreeStyleProject();

        EnvInjectJobPropertyInfo jobPropertyInfo = new EnvInjectJobPropertyInfo(null, "REPO=trivial-maven", null, null, false, null);
        EnvInjectJobProperty envInjectJobProperty = new EnvInjectJobProperty(jobPropertyInfo);
        envInjectJobProperty.setOn(true);
        project.addProperty(envInjectJobProperty);

        TaskListener listener = jenkins.createTaskListener();
        EnvVars environment = project.getEnvironment(jenkins.getInstance(), listener);
        assertNotNull(environment.get("REPO"));
    }

    @Issue("JENKINS-71343")
    @Test
    void overridingExistingVariableIsNotAnError() throws Exception {
        jenkins.jenkins.getGlobalNodeProperties().add(
                new EnvironmentVariablesNodeProperty(new EnvironmentVariablesNodeProperty.Entry("EXAMPLE_VARIABLE", "global")));
        FreeStyleProject project = jenkins.createFreeStyleProject();
        EnvInjectJobProperty property = new EnvInjectJobProperty(
                new EnvInjectJobPropertyInfo(null, "EXAMPLE_VARIABLE=injected\nOTHER=value", null, null, false, null));
        property.setOn(true);
        project.addProperty(property);

        ByteArrayOutputStream log = new ByteArrayOutputStream();
        EnvVars environment = project.getEnvironment(jenkins.jenkins, new StreamTaskListener(log, StandardCharsets.UTF_8));
        String output = log.toString(StandardCharsets.UTF_8);
        assertEquals("value", environment.get("OTHER"));
        assertFalse(output.contains("ERROR"), output);
        assertFalse(output.contains("differ only in case"), output);
    }

    @Test
    void namesDifferingOnlyInCaseAreReported() throws Exception {
        FreeStyleProject project = jenkins.createFreeStyleProject();
        EnvInjectJobProperty property = new EnvInjectJobProperty(
                new EnvInjectJobPropertyInfo(null, "Foo=1\nFOO=2\nBAR=3", null, null, false, null));
        property.setOn(true);
        project.addProperty(property);

        ByteArrayOutputStream log = new ByteArrayOutputStream();
        project.getEnvironment(jenkins.jenkins, new StreamTaskListener(log, StandardCharsets.UTF_8));
        String output = log.toString(StandardCharsets.UTF_8);
        assertTrue(output.contains("differ only in case") && output.contains("FOO, Foo"), output);
        assertFalse(output.contains("BAR"), output);
    }

    @Test
    void caseInsensitiveCollisions() {
        assertEquals(Set.of("FOO", "Foo"), EnvInjectEnvVarsContributor.caseInsensitiveCollisions(Set.of("Foo", "FOO", "BAR")));
        assertTrue(EnvInjectEnvVarsContributor.caseInsensitiveCollisions(Set.of("PATH", "HOME")).isEmpty());
    }

    public void notAvailableEnvVarsJob() throws Exception {
        FreeStyleProject project = jenkins.createFreeStyleProject("notAvailableEnvVarsJob");

        EnvInjectJobPropertyInfo jobPropertyInfo = new EnvInjectJobPropertyInfo(null, "VAR1=${WORKSPACE}\nVAR2=${JOB_NAME}", null, null, false, null);
        EnvInjectJobProperty envInjectJobProperty = new EnvInjectJobProperty(jobPropertyInfo);
        envInjectJobProperty.setOn(true);
        project.addProperty(envInjectJobProperty);

        TaskListener listener = jenkins.createTaskListener();
        EnvVars environment = project.getEnvironment(jenkins.getInstance(), listener);
        assertEquals("${WORKSPACE}", environment.get("VAR1"));
        assertEquals("notAvailableEnvVarsJob", environment.get("VAR2"));
    }
}
