package zadanie2b_sync;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

class SynchronizedPrinter {
    private int printedJobs = 0;
    private int totalPages = 0;

    public synchronized String printDocument(String userName, String docTitle, int pages)
            throws InterruptedException {
        Thread.sleep(pages * 25L);
        printedJobs++;
        totalPages += pages;
        String summary = String.format("Zadanie #%02d: %-9s wydrukowal '%s' (%d str.)",
                printedJobs, userName, docTitle, pages);
        System.out.println("[Drukarka-Sync] " + summary);
        return summary;
    }

    public synchronized int getPrintedJobs() {
        return printedJobs;
    }

    public synchronized int getTotalPages() {
        return totalPages;
    }
}

public class SynchronizedPrinterDemo {

    private static final int USER_COUNT = 5;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Symulacja drukarki: metody synchronizowane (synchronized)\n");

        SynchronizedPrinter printer = new SynchronizedPrinter();
        List<Thread> users = new ArrayList<>();

        for (int u = 1; u <= USER_COUNT; u++) {
            final String user = "User-" + u;
            Thread thread = new Thread(() -> {
                ThreadLocalRandom rnd = ThreadLocalRandom.current();
                try {
                    for (int doc = 1; doc <= 2; doc++) {
                        int pages = rnd.nextInt(2, 6);
                        printer.printDocument(user, "Raport_" + doc + ".pdf", pages);
                        Thread.sleep(rnd.nextInt(15, 40));
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }, user);
            users.add(thread);
            thread.start();
        }

        for (Thread user : users) {
            user.join();
        }

        System.out.printf("%nPodsumowanie: wydrukowano %d zadan (%d stron lacznie).%n",
                printer.getPrintedJobs(), printer.getTotalPages());
    }
}
