package envelope.test.agentlib;

public class TestAgent {
    public static void premain(String agentArguments, java.lang.instrument.Instrumentation instrumentation) {
        System.setProperty("envelope.test.agent.ran", agentArguments);
    }
}
