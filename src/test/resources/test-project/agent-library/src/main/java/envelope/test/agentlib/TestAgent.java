package envelope.test.agentlib;

public class TestAgent {
    public static void premain(String agentArguments, java.lang.instrument.Instrumentation instrumentation) {
        System.setProperty("envelope.test.agent.ran", agentArguments);
        System.setProperty("envelope.test.agent.times", Integer.toString(Integer.getInteger("envelope.test.agent.times", 0) + 1));
    }
}
