package envelope.test.extraclasspath;

public class Main {
    public static void main(String[] args) throws Exception {
        try {
            // Extra is only reachable through the extra classpath directory
            Class.forName("envelope.test.extraclasspathlib.Extra", true, Thread.currentThread().getContextClassLoader());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("The extra classpath directory wasn't added to the classpath", e);
        }
        System.out.println("Hello World!!");
    }
}
