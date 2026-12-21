package org.jenkinsci.plugins.envinject.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import hudson.model.TaskListener;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.jenkinsci.lib.envinject.EnvInjectLogger;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.Issue;

class EnvInjectEnvVarsResolveTest {

    private final EnvInjectEnvVars service = new EnvInjectEnvVars(new EnvInjectLogger(TaskListener.NULL));

    @Test
    @Issue("JENKINS-28328")
    void appendingToUnsetVariableDoesNotGrow() {
        Map<String, String> vars = new LinkedHashMap<>();
        vars.put("LD_LIBRARY_PATH", "/ref/dist/lib:$LD_LIBRARY_PATH");

        for (int i = 0; i < 5; i++) {
            service.resolveVars(vars, vars);
        }

        assertEquals("/ref/dist/lib:$LD_LIBRARY_PATH", vars.get("LD_LIBRARY_PATH"));
        assertEquals("/ref/dist/lib:", service.removeUnsetVars(vars).get("LD_LIBRARY_PATH"));
    }

    @Test
    void appendingToVariableFromAnotherMapStillExpands() {
        Map<String, String> vars = new LinkedHashMap<>();
        vars.put("PATH", "/opt/tool/bin:$PATH");
        Map<String, String> env = new HashMap<>();
        env.put("PATH", "/usr/bin");

        service.resolveVars(vars, env);

        assertEquals("/opt/tool/bin:/usr/bin", vars.get("PATH"));
    }

    @Test
    void variablesStillResolveEachOther() {
        Map<String, String> vars = new LinkedHashMap<>();
        vars.put("BASE", "/opt");
        vars.put("BIN", "$BASE/bin");

        service.resolveVars(vars, vars);

        assertEquals("/opt/bin", vars.get("BIN"));
    }
}
