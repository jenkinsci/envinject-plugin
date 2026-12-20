package org.jenkinsci.plugins.envinject;

import hudson.EnvVars;
import hudson.Extension;
import hudson.model.*;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * @since 1.92
 */
@Extension
public class EnvInjectEnvVarsContributor extends EnvironmentContributor {

    @Override
    @SuppressWarnings("rawtypes")
    public void buildEnvironmentFor(Job job, EnvVars env, TaskListener listener) throws IOException, InterruptedException {
        EnvInjectJobProperty jobProperty = (EnvInjectJobProperty) job.getProperty(EnvInjectJobProperty.class);
        if (jobProperty != null && jobProperty.isOn()) {
            EnvInjectJobPropertyInfo jobPropertyInfo = jobProperty.getInfo();

            // Processes "Properties Content"
            if (jobPropertyInfo != null) {
                Map<String, String> result = jobPropertyInfo.getPropertiesContentMap(env);
                if (result != null) {
                    // Overriding a variable that already exists is expected (JENKINS-71343). Only names that
                    // differ just in case collide, since EnvVars ignores case and one silently replaces the other.
                    Set<String> collisions = caseInsensitiveCollisions(result.keySet());
                    if (!collisions.isEmpty()) {
                        listener.getLogger().println("[EnvInject] - WARNING: These injected variables differ only in case, "
                                + "so only one of each group is kept: " + String.join(", ", collisions));
                    }
                    env.putAll(result);
                }
            }
        }
    }

    static Set<String> caseInsensitiveCollisions(Set<String> names) {
        Map<String, Set<String>> byUpperCase = new TreeMap<>();
        for (String name : names) {
            byUpperCase.computeIfAbsent(name.toUpperCase(Locale.ENGLISH), k -> new TreeSet<>()).add(name);
        }
        Set<String> collisions = new TreeSet<>();
        for (Set<String> group : byUpperCase.values()) {
            if (group.size() > 1) {
                collisions.addAll(group);
            }
        }
        return collisions;
    }
}
