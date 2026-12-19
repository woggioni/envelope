package net.woggioni.envelope;

import java.io.InputStream;
import java.lang.instrument.Instrumentation;
import java.lang.reflect.Method;
import java.net.URL;
import java.util.Enumeration;
import java.util.Map;
import java.util.Properties;
import lombok.SneakyThrows;

class JavaAgentLauncher {

    // Set by the JVM through agentmain, that runs before Launcher.main
    private static Instrumentation instrumentation;

    public static void agentmain(String agentArguments, Instrumentation instrumentation) {
        JavaAgentLauncher.instrumentation = instrumentation;
    }

    /**
     * The JVM calls {@link #agentmain} before {@link Launcher#main}, when no class loader can see the
     * libraries yet, so the launcher starts the agents itself once the application class loader
     * exists and before the main class is loaded, like it happens with {@code -javaagent}.
     */
    @SneakyThrows
    static void startAgents(ClassLoader classLoader) {
        // no Launcher-Agent-Class, e.g. on Java 8
        if(instrumentation == null) return;
        Enumeration<URL> it = JavaAgentLauncher.class.getClassLoader().getResources(Constants.JAVA_AGENTS_FILE);
        while (it.hasMoreElements()) {
            URL url = it.nextElement();
            Properties properties = new Properties();
            try (InputStream is = url.openStream()) {
                properties.load(is);
            }
            for (Map.Entry<Object, Object> entry : properties.entrySet()) {
                String agentClassName = (String) entry.getKey();
                String agentArgs = (String) entry.getValue();
                Class<?> agentClass = classLoader.loadClass(agentClassName);
                Method premainMethod = agentClass.getMethod("premain", String.class, Instrumentation.class);
                // shortcut: an agent in a named module must export its package since the caller is in the unnamed module, upgrade when an agent needs a non-exported package
                premainMethod.invoke(null, agentArgs, instrumentation);
            }
        }
    }
}