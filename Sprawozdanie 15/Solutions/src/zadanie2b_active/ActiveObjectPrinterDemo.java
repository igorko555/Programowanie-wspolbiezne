package zadanie2b_active;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.atomic.AtomicLong;

enum PrintPriority {
    URGENT(3), NORMAL(2), BACKGROUND(1);

    final int weight;

    PrintPriority(int weight) {
        this.weight = weight;
    }
}

class PrinterServant {
    private int jobCounter = 0;
    private int totalPages = 0;

    public String print(String user, String docName, int pages, PrintPriority priority)
            throws InterruptedException {
        Thread.sleep(pages * 25L);
        jobCounter++;
        totalPages += pages;
        return String.format("Wydruk #%02d [%-10s] %-8s -> %-16s (%d str.)",
                jobCounter, priority, user, docName, pages);
    }

    public int getJobCounter() {
        return jobCounter;
    }

    public int getTotalPages() {
        return totalPages;
    }
}

class PrintMethodRequest implements Comparable<PrintMethodRequest> {
    private static final AtomicLong SEQ = new AtomicLong(0);

    private final long seq;
    private final String user;
    private final String docName;
    private final int pages;
    private final PrintPriority priority;
    private final CompletableFuture<String> future;
    private final boolean stopMarker;

    PrintMethodRequest(String user, String docName, int pages, PrintPriority priority,
                       CompletableFuture<String> future, boolean stopMarker) {
        this.seq = SEQ.incrementAndGet();
        this.user = user;
        this.docName = docName;
        this.pages = pages;
        this.priority = priority;
        this.future = future;
        this.stopMarker = stopMarker;
    }

    boolean isStopMarker() {
        return stopMarker;
    }

    void call(PrinterServant servant) {
        try {
            String result = servant.print(user, docName, pages, priority);
            System.out.println("[Drukarka-AO] " + result);
            future.complete(result);
        } catch (Exception e) {
            future.completeExceptionally(e);
        }
    }

    @Override
    public int compareTo(PrintMethodRequest other) {
        if (this.stopMarker != other.stopMarker) {
            return this.stopMarker ? 1 : -1;
        }
        int cmp = Integer.compare(other.priority.weight, this.priority.weight);
        if (cmp != 0) {
            return cmp;
        }
        return Long.compare(this.seq, other.seq);
    }
}

class ActivePrinter {
    private final PriorityBlockingQueue<PrintMethodRequest> queue = new PriorityBlockingQueue<>();
    private final PrinterServant servant = new PrinterServant();
    private final Thread scheduler;

    ActivePrinter() {
        scheduler = new Thread(() -> {
            try {
                while (true) {
                    PrintMethodRequest req = queue.take();
                    if (req.isStopMarker()) {
                        break;
                    }
                    req.call(servant);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Printer-Scheduler");
        scheduler.start();
    }

    public Future<String> printAsync(String user, String docName, int pages, PrintPriority priority) {
        CompletableFuture<String> future = new CompletableFuture<>();
        queue.put(new PrintMethodRequest(user, docName, pages, priority, future, false));
        return future;
    }

    public void shutdown() throws InterruptedException {
        queue.put(new PrintMethodRequest("STOP", "", 0, PrintPriority.BACKGROUND, new CompletableFuture<>(), true));
        scheduler.join();
    }

    public int getTotalJobs() {
        return servant.getJobCounter();
    }

    public int getTotalPages() {
        return servant.getTotalPages();
    }
}

public class ActiveObjectPrinterDemo {

    public static void main(String[] args) throws Exception {
        System.out.println("Symulacja drukarki: wzorzec Aktywny Obiekt z priorytetami zadan\n");

        ActivePrinter printer = new ActivePrinter();
        List<Future<String>> results = new ArrayList<>();

        results.add(printer.printAsync("Jan", "Umowa.pdf", 4, PrintPriority.NORMAL));
        results.add(printer.printAsync("Kamil", "Archiwum.pdf", 5, PrintPriority.BACKGROUND));
        results.add(printer.printAsync("Dziekan", "Protokol_PILNE.pdf", 3, PrintPriority.URGENT));
        results.add(printer.printAsync("Ola", "Notatki.pdf", 3, PrintPriority.NORMAL));
        results.add(printer.printAsync("Kierownik", "Faktura_PILNE.pdf", 2, PrintPriority.URGENT));
        results.add(printer.printAsync("Marek", "Kopia.pdf", 4, PrintPriority.BACKGROUND));

        System.out.println("[Klienci] Zlecono asynchronicznie " + results.size() + " wydrukow.\n");

        for (Future<String> future : results) {
            future.get();
        }

        printer.shutdown();
        System.out.printf("%nPodsumowanie: zakonczono %d wydrukow (%d stron) wg priorytetow.%n",
                printer.getTotalJobs(), printer.getTotalPages());
    }
}
