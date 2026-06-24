package cz.trinera.anakon.data_importer.process;

public class ProcessContextProvider {

    private static final ThreadLocal<ProcessContext> CURRENT = new ThreadLocal<>();

    public static void set(ProcessContext ctx) {
        CURRENT.set(ctx);
    }

    public static ProcessContext get() {
        return CURRENT.get();
    }

    public static void clear() {
        CURRENT.remove();
    }

}
