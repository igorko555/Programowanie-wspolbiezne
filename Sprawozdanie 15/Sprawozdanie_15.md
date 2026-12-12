# Politechnika Świętokrzyska w Kielcach
## Wydział Elektrotechniki, Automatyki i Informatyki
### Katedra Systemów Informatycznych

---

| **Politechnika Świętokrzyska**<br>**Wydział Elektrotechniki Automatyki i Informatyki** |
| :--- |
| **Programowanie Współbieżne – Laboratorium** |
| **Numer grupy:** 3ID11B &nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp; **Autor:** Ihor Namachynskyi / Artem Hizhovskyi &nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp; **Data wykonania ćwiczenia:** |
| **Sprawozdanie nr 15: Framework Fork/Join, wzorzec Aktywny Obiekt oraz wielowątkowe serwery TCP** |

---

## 1. Cel ćwiczenia
Celem laboratorium było zastosowanie algorytmu Fork/Join do zliczania rozmiaru katalogów i sortowania tablic, wykonanie symulacji windy oraz drukarki dwoma sposobami (metody synchronizowane i Aktywny Obiekt z priorytetami), a także porównanie pięciu wielowątkowych wariantów serwera TCP dla banku i sklepu.

---

## 2. Przebieg ćwiczenia

### 1. Algorytm Fork/Join – rozmiar katalogu i sortowanie tablicy
W pierwszym zadaniu utworzono program Zadanie1 zawierający dwie klasy rozszerzające RecursiveTask: DirSizeTask do rekurencyjnego obliczania łącznego rozmiaru plików we wszystkich podkatalogach oraz MergeSortTask do sortowania przez scalanie z warunkiem podziału wykonywanym dopóki długość tablicy jest większa od 2.

Poprawność działania algorytmu sortującego zweryfikowano zarówno na krótkiej tablicy przykładowej, jak i w teście porównawczym z metodą Arrays.sort na zbiorze 10 000 losowych elementów.

*Rysunek 1. Wynik działania programu Zadanie1 wykorzystującego framework Fork/Join.*

### 2. Symulacja windy i drukarki – metody synchronizowane i Aktywny Obiekt
W drugim zadaniu zaimplementowano w pliku Zadanie2 symulację windy oraz drukarki na dwa sposoby: przy użyciu metod synchronizowanych (SyncElevator, SyncPrinter) oraz zgodnie ze wzorcem Aktywny Obiekt (ActiveElevator, ActivePrinter) z osobnym wątkiem wykonawczym pobierającym zadania z kolejki PriorityBlockingQueue i zwracającym wynik przez Future.

Różne priorytety zadań dodano poprzez wprowadzenie pola priority w obiekcie zadania PriorityTask implementującym interfejs Comparable, dzięki czemu zadania o wyższym priorytecie (np. VIP lub dokument pilny) są realizowane przez planistę przed zadaniami o niższym priorytecie.

*Rysunek 2. Porównanie metod synchronizowanych i Aktywnego Obiektu z priorytetami dla windy i drukarki.*

### 3. Klient i serwer banku oraz sklepu – porównanie pięciu wariantów
W trzecim zadaniu napisano program Zadanie3 wzorowany na architekturze serwera echa, realizujący serwer banku (operacje DEPOSIT, WITHDRAW, TRANSFER) oraz serwer sklepu (zakup produktów Laptop i Mysz z ochroną przed ujemnym stanem magazynowym). Dla obu usług przetestowano pięć strategii wykonywania zadań przy dziewięciu równoczesnych klientach: ten sam wątek, nowy wątek na klienta, SingleThreadExecutor, CachedThreadPool oraz FixedThreadPool(3).

Pomiary wykazały spójność końcowego stanu kont i magazynu we wszystkich próbach oraz blisko dziesięciokrotne przyspieszenie wariantów wielowątkowych (~110 ms) i około trzykrotne dla puli FixedThreadPool(3) (~333 ms) względem obsługi jednowątkowej (~990 ms).

*Rysunek 3. Zestawienie czasów wykonania dla pięciu wariantów serwera banku i sklepu.*

---

## 3. Kody źródłowe

### 1. zadanie1 - Zadanie1.java
```java
package zadanie1;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;

public class Zadanie1 {

    static class DirSizeTask extends RecursiveTask<Long> {
        private static final long serialVersionUID = 1L;
        private final File dir;

        DirSizeTask(File dir) {
            this.dir = dir;
        }

        @Override
        protected Long compute() {
            long totalSize = 0;
            List<DirSizeTask> subTasks = new ArrayList<>();
            File[] files = dir.listFiles();

            if (files != null) {
                for (File f : files) {
                    if (f.isDirectory()) {
                        DirSizeTask task = new DirSizeTask(f);
                        task.fork();
                        subTasks.add(task);
                    } else {
                        totalSize += f.length();
                    }
                }
            }

            for (DirSizeTask task : subTasks) {
                totalSize += task.join();
            }
            return totalSize;
        }
    }

    static class MergeSortTask extends RecursiveTask<int[]> {
        private static final long serialVersionUID = 1L;
        private final int[] array;

        MergeSortTask(int[] array) {
            this.array = array;
        }

        @Override
        protected int[] compute() {
            if (array.length <= 1) {
                return array;
            }
            if (array.length == 2) {
                if (array[0] > array[1]) {
                    return new int[] { array[1], array[0] };
                }
                return array;
            }

            int mid = array.length / 2;
            MergeSortTask left = new MergeSortTask(Arrays.copyOfRange(array, 0, mid));
            MergeSortTask right = new MergeSortTask(Arrays.copyOfRange(array, mid, array.length));

            left.fork();
            int[] rightSorted = right.compute();
            int[] leftSorted = left.join();
            return merge(leftSorted, rightSorted);
        }

        private static int[] merge(int[] left, int[] right) {
            int[] result = new int[left.length + right.length];
            int i = 0, j = 0, k = 0;
            while (i < left.length && j < right.length) {
                result[k++] = (left[i] <= right[j]) ? left[i++] : right[j++];
            }
            while (i < left.length) result[k++] = left[i++];
            while (j < right.length) result[k++] = right[j++];
            return result;
        }
    }

    public static void main(String[] args) {
        ForkJoinPool pool = ForkJoinPool.commonPool();

        System.out.println("a) Fork/Join - zliczanie rozmiaru katalogu:");
        File folder = new File(System.getProperty("user.dir"));
        long sizeBytes = pool.invoke(new DirSizeTask(folder));
        System.out.println("Katalog: " + folder.getAbsolutePath());
        System.out.printf("Laczny rozmiar: %d B (%.2f MB)%n", sizeBytes, sizeBytes / (1024.0 * 1024.0));

        System.out.println("\nb) Fork/Join - sortowanie tablicy (podzial dla dlugosci > 2):");
        int[] sample = { 38, 7, 15, 2, 99, 12, 4, 21 };
        System.out.println("Przed: " + Arrays.toString(sample));
        int[] sortedSample = pool.invoke(new MergeSortTask(sample));
        System.out.println("Po:    " + Arrays.toString(sortedSample));

        int[] big = new int[10_000];
        Random rnd = new Random(1);
        for (int i = 0; i < big.length; i++) big[i] = rnd.nextInt(50_000);
        int[] expected = big.clone();
        Arrays.sort(expected);
        int[] sortedBig = pool.invoke(new MergeSortTask(big));
        System.out.println("Test 10000 elementow zgodny z Arrays.sort: " + Arrays.equals(sortedBig, expected));
    }
}
```

### 2. zadanie2 - Zadanie2.java
```java
package zadanie2;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.concurrent.PriorityBlockingQueue;

public class Zadanie2 {

    static class SyncElevator {
        private int currentFloor = 0;

        public synchronized void ride(String user, int from, int to) throws InterruptedException {
            Thread.sleep(Math.abs(currentFloor - from) * 15L + Math.abs(to - from) * 20L);
            currentFloor = to;
            System.out.println("  [Winda-Sync] " + user + " przejechal z " + from + " na " + to);
        }
    }

    static class SyncPrinter {
        public synchronized void print(String user, String doc) throws InterruptedException {
            Thread.sleep(80);
            System.out.println("  [Drukarka-Sync] " + user + " wydrukowal: " + doc);
        }
    }

    static class PriorityTask implements Runnable, Comparable<PriorityTask> {
        final int priority;
        final Runnable action;

        PriorityTask(int priority, Runnable action) {
            this.priority = priority;
            this.action = action;
        }

        @Override
        public void run() {
            action.run();
        }

        @Override
        public int compareTo(PriorityTask other) {
            return Integer.compare(other.priority, this.priority);
        }
    }

    static class ActiveWorker {
        private final PriorityBlockingQueue<PriorityTask> queue = new PriorityBlockingQueue<>();
        private final Thread worker;

        ActiveWorker(String name) {
            worker = new Thread(() -> {
                try {
                    while (true) {
                        PriorityTask task = queue.take();
                        if (task.priority < 0) break;
                        task.run();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }, name);
            worker.start();
        }

        public Future<String> submit(int priority, java.util.concurrent.Callable<String> work) {
            CompletableFuture<String> future = new CompletableFuture<>();
            queue.put(new PriorityTask(priority, () -> {
                try {
                    future.complete(work.call());
                } catch (Exception e) {
                    future.completeExceptionally(e);
                }
            }));
            return future;
        }

        public void stop() throws InterruptedException {
            queue.put(new PriorityTask(-1, () -> {}));
            worker.join();
        }
    }

    static class ActiveElevator {
        private final ActiveWorker active = new ActiveWorker("Winda-AO");
        private int floor = 0;

        public Future<String> ride(String user, int from, int to, int priority) {
            return active.submit(priority, () -> {
                Thread.sleep(Math.abs(floor - from) * 15L + Math.abs(to - from) * 20L);
                floor = to;
                String msg = "  [Winda-AO | priorytet=" + priority + "] " + user + ": " + from + " -> " + to;
                System.out.println(msg);
                return msg;
            });
        }

        public void stop() throws InterruptedException {
            active.stop();
        }
    }

    static class ActivePrinter {
        private final ActiveWorker active = new ActiveWorker("Drukarka-AO");

        public Future<String> print(String user, String doc, int priority) {
            return active.submit(priority, () -> {
                Thread.sleep(80);
                String msg = "  [Drukarka-AO | priorytet=" + priority + "] " + user + " -> " + doc;
                System.out.println(msg);
                return msg;
            });
        }

        public void stop() throws InterruptedException {
            active.stop();
        }
    }

    public static void main(String[] args) throws Exception {
        System.out.println("a) Winda - metody synchronized:");
        SyncElevator syncElevator = new SyncElevator();
        Thread[] riders = {
                new Thread(() -> runQuiet(() -> syncElevator.ride("Ala", 0, 5))),
                new Thread(() -> runQuiet(() -> syncElevator.ride("Jan", 2, 7))),
                new Thread(() -> runQuiet(() -> syncElevator.ride("Ola", 6, 1)))
        };
        for (Thread t : riders) t.start();
        for (Thread t : riders) t.join();

        System.out.println("\na) Winda - Aktywny Obiekt z priorytetami (wyzsza liczba = wyzszy priorytet):");
        ActiveElevator activeElevator = new ActiveElevator();
        List<Future<String>> rideFutures = new ArrayList<>();
        rideFutures.add(activeElevator.ride("Piotr", 0, 6, 1));
        rideFutures.add(activeElevator.ride("Marek", 2, 4, 1));
        rideFutures.add(activeElevator.ride("VIP", 5, 0, 10));
        rideFutures.add(activeElevator.ride("Anna", 1, 3, 5));
        for (Future<String> f : rideFutures) f.get();
        activeElevator.stop();

        System.out.println("\nb) Drukarka - metody synchronized:");
        SyncPrinter syncPrinter = new SyncPrinter();
        Thread[] printers = {
                new Thread(() -> runQuiet(() -> syncPrinter.print("User-1", "Umowa.pdf"))),
                new Thread(() -> runQuiet(() -> syncPrinter.print("User-2", "Raport.pdf"))),
                new Thread(() -> runQuiet(() -> syncPrinter.print("User-3", "Notatki.pdf")))
        };
        for (Thread t : printers) t.start();
        for (Thread t : printers) t.join();

        System.out.println("\nb) Drukarka - Aktywny Obiekt z priorytetami:");
        ActivePrinter activePrinter = new ActivePrinter();
        List<Future<String>> printFutures = new ArrayList<>();
        printFutures.add(activePrinter.print("Jan", "Archiwum.pdf", 1));
        printFutures.add(activePrinter.print("Kasia", "Tekst.pdf", 3));
        printFutures.add(activePrinter.print("Dziekan", "Protokol_PILNE.pdf", 10));
        printFutures.add(activePrinter.print("Tomek", "Faktura.pdf", 5));
        for (Future<String> f : printFutures) f.get();
        activePrinter.stop();
    }

    interface CheckedRunnable { void run() throws Exception; }

    private static void runQuiet(CheckedRunnable r) {
        try { r.run(); } catch (Exception e) { Thread.currentThread().interrupt(); }
    }
}
```

### 3. zadanie3 - Zadanie3.java
```java
package zadanie3;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Zadanie3 {

    interface RequestHandler {
        String handle(String command);
    }

    static class BankService implements RequestHandler {
        private int konto1 = 1000;
        private int konto2 = 1000;

        @Override
        public synchronized String handle(String cmd) {
            String[] parts = cmd.split(" ");
            if ("DEPOSIT".equals(parts[0])) {
                konto1 += Integer.parseInt(parts[1]);
                return "OK DEPOSIT -> konto1=" + konto1;
            }
            if ("WITHDRAW".equals(parts[0])) {
                int kwota = Integer.parseInt(parts[1]);
                if (konto1 < kwota) return "BRAK SRODKOW";
                konto1 -= kwota;
                return "OK WITHDRAW -> konto1=" + konto1;
            }
            if ("TRANSFER".equals(parts[0])) {
                int kwota = Integer.parseInt(parts[1]);
                if (konto1 < kwota) return "BRAK SRODKOW";
                konto1 -= kwota;
                konto2 += kwota;
                return "OK TRANSFER -> konto1=" + konto1 + ", konto2=" + konto2;
            }
            return "STAN: konto1=" + konto1 + ", konto2=" + konto2;
        }
    }

    static class ShopService implements RequestHandler {
        private int laptop = 4;
        private int mysz = 10;

        @Override
        public synchronized String handle(String cmd) {
            if ("BUY Laptop".equals(cmd)) {
                if (laptop > 0) {
                    laptop--;
                    return "KUPIENO Laptop (zostalo: " + laptop + ")";
                }
                return "BRAK TOWARU Laptop";
            }
            if ("BUY Mysz".equals(cmd)) {
                if (mysz > 0) {
                    mysz--;
                    return "KUPIENO Mysz (zostalo: " + mysz + ")";
                }
                return "BRAK TOWARU Mysz";
            }
            return "OFERTA: Laptop=" + laptop + ", Mysz=" + mysz;
        }
    }

    private static void runVariant(String variantName, Executor executor,
                                   RequestHandler handler, List<String> commands) throws Exception {
        ServerSocket server = new ServerSocket(0);
        int port = server.getLocalPort();
        int clientCount = commands.size();
        CountDownLatch done = new CountDownLatch(clientCount);

        Thread serverThread = new Thread(() -> {
            try {
                for (int i = 0; i < clientCount; i++) {
                    Socket client = server.accept();
                    executor.execute(() -> {
                        try (Socket s = client;
                             BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
                             PrintWriter out = new PrintWriter(s.getOutputStream(), true)) {
                            String req = in.readLine();
                            Thread.sleep(100);
                            out.println(handler.handle(req));
                        } catch (Exception ignored) {
                        } finally {
                            done.countDown();
                        }
                    });
                }
                done.await();
                server.close();
            } catch (Exception ignored) {
            }
        });
        serverThread.start();

        long startMs = System.currentTimeMillis();
        Thread[] clients = new Thread[clientCount];
        String[] responses = new String[clientCount];
        for (int i = 0; i < clientCount; i++) {
            final int id = i;
            clients[i] = new Thread(() -> {
                try (Socket s = new Socket("localhost", port);
                     PrintWriter out = new PrintWriter(s.getOutputStream(), true);
                     BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()))) {
                    out.println(commands.get(id));
                    responses[id] = in.readLine();
                } catch (IOException e) {
                    responses[id] = "ERR";
                }
            });
            clients[i].start();
        }
        for (Thread c : clients) c.join();
        serverThread.join();
        if (executor instanceof ExecutorService) {
            ((ExecutorService) executor).shutdown();
        }

        long elapsedMs = System.currentTimeMillis() - startMs;
        System.out.printf("  %-20s | czas: %4d ms | przyklad: %s | stan koncowy: %s%n",
                variantName, elapsedMs, responses[0], handler.handle("STATUS"));
    }

    private static void compareVariants(String title, java.util.function.Supplier<RequestHandler> factory,
                                        List<String> commands) throws Exception {
        System.out.println("=== " + title + " (" + commands.size() + " klientow) ===");
        runVariant("1. Ten sam watek", Runnable::run, factory.get(), commands);
        runVariant("2. Nowy watek", r -> new Thread(r).start(), factory.get(), commands);
        runVariant("3. SingleThread", Executors.newSingleThreadExecutor(), factory.get(), commands);
        runVariant("4. CachedPool", Executors.newCachedThreadPool(), factory.get(), commands);
        runVariant("5. FixedPool(3)", Executors.newFixedThreadPool(3), factory.get(), commands);
    }

    public static void main(String[] args) throws Exception {
        List<String> bankCommands = List.of(
                "DEPOSIT 100", "WITHDRAW 50", "TRANSFER 200",
                "DEPOSIT 100", "WITHDRAW 50", "TRANSFER 200",
                "DEPOSIT 100", "WITHDRAW 50", "TRANSFER 200"
        );
        compareVariants("a) Klient i Serwer Banku", BankService::new, bankCommands);

        System.out.println();

        List<String> shopCommands = List.of(
                "BUY Laptop", "BUY Mysz", "BUY Laptop",
                "BUY Laptop", "BUY Mysz", "BUY Laptop",
                "BUY Laptop", "BUY Mysz", "BUY Mysz"
        );
        compareVariants("b) Klient i Serwer Sklepu", ShopService::new, shopCommands);
    }
}
```
