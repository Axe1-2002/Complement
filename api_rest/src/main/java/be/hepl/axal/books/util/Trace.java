package be.hepl.axal.books.util;

/**
 * Permet de suivre le passage d'une requete dans les couches
 * sans introduire de framework de logging dans cette API artisanale.
 */
public final class Trace {
    private Trace() {
    }

    public static void log(String layer, String message) {
        System.out.printf("[%s] [%-10s] %s%n",
                Thread.currentThread().getName(), layer, message);
    }
}
