package envelope.test.agent;

public class Main {
    public static void main(String[] args) {
        if(!"agent-argument".equals(System.getProperty("envelope.test.agent.ran"))) {
            throw new IllegalStateException("The java agent didn't run before the application");
        }
        if(!"1".equals(System.getProperty("envelope.test.agent.times"))) {
            throw new IllegalStateException("The java agent ran " + System.getProperty("envelope.test.agent.times") + " times");
        }
        System.out.println("Hello World!!");
    }
}
