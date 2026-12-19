package envelope.test.duplicate;

public class Main {
    public static void main(String[] args) throws Exception {
        ClassLoader classLoader = Main.class.getClassLoader();
        // the bundled duplicate.jar comes first, like on the module path, so it has to win
        Class.forName("envelope.test.duplicate.first.First", false, classLoader);
        try {
            Class.forName("envelope.test.duplicate.second.Second", false, classLoader);
            throw new IllegalStateException("The duplicate.jar from the extra classpath shadowed the bundled one");
        } catch(ClassNotFoundException expected) {

        }
    }
}
