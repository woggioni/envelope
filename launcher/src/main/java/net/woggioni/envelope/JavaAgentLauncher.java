package net.woggioni.envelope;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.instrument.Instrumentation;
import java.lang.reflect.Method;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Enumeration;
import java.util.Map;
import java.util.Properties;
import lombok.SneakyThrows;

class JavaAgentLauncher {

    // Set by the JVM through premain or agentmain, both run before Launcher.main
    private static Instrumentation instrumentation;

    private static boolean started;

    public static void premain(String agentArguments, Instrumentation instrumentation) {
        JavaAgentLauncher.instrumentation = instrumentation;
        // an archive that is only the agent of another application has no launcher to start the agents later
        if(!isTheMainApplication()) {
            URL[] urls = Launcher.openClasspath(Launcher.findCurrentJar()).stream().map(Launcher::getURL).toArray(URL[]::new);
            startAgents(new URLClassLoader(urls, ClassLoader.getSystemClassLoader()));
        }
    }

    public static void agentmain(String agentArguments, Instrumentation instrumentation) {
        JavaAgentLauncher.instrumentation = instrumentation;
    }

    /**
     * The JVM calls {@link #premain} and {@link #agentmain} before {@link Launcher#main}, when no class
     * loader can see the libraries yet, so the launcher starts the agents itself once the application
     * class loader exists and before the main class is loaded, like it happens with {@code -javaagent}.
     */
    @SneakyThrows
    static void startAgents(ClassLoader classLoader) {
        // neither -javaagent nor Launcher-Agent-Class was given, e.g. on Java 8, or premain already did it
        if(instrumentation == null || started) return;
        started = true;
        // the agent jar of -javaagent ends up on the class path next to the application, so only the list of this archive counts
        String archive = archive().toExternalForm() + "!/";
        Enumeration<URL> it = JavaAgentLauncher.class.getClassLoader().getResources(Constants.JAVA_AGENTS_FILE);
        while (it.hasMoreElements()) {
            URL url = it.nextElement();
            if(!url.getFile().startsWith(archive)) continue;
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

    // shortcut: `sun.java.command` isn't a documented property, it holds the archive given to -jar or the name of the main class, upgrade to a class load trigger if a JVM doesn't set it
    private static boolean isTheMainApplication() {
        String command = System.getProperty("sun.java.command");
        try {
            return Launcher.class.getName().equals(command) || (command != null && new File(command).getCanonicalFile()
                    .equals(new File(archive().toURI()).getCanonicalFile()));
        } catch(IOException | URISyntaxException ex) {
            return false;
        }
    }

    private static URL archive() {
        return JavaAgentLauncher.class.getProtectionDomain().getCodeSource().getLocation();
    }
}
