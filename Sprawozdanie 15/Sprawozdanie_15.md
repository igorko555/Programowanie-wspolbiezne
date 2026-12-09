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
Celem laboratorium było zaimplementowanie rekurencyjnych algorytmów równoległych w oparciu o framework Fork/Join, porównanie synchronizacji opartej na metodach synchronized oraz wzorcu Aktywny Obiekt (z uwzględnieniem priorytetów zadań) dla windy i drukarki, a także opracowanie i analiza wydajnościowa pięciu wielowątkowych architektur serwerów TCP dla banku i sklepu.

---

## 2. Przebieg ćwiczenia

### 1. Algorytm Fork/Join – zliczanie rozmiaru plików w katalogu
W podpunkcie 1a utworzono program DirectorySizeForkJoinDemo z klasą DirectorySizeTask dziedziczącą po RecursiveTask<Long>. Dla każdego napotkanego podkatalogu zadanie tworzyło osobne podzadanie potomne uruchamiane metodą fork(), sumując jednocześnie rozmiary plików bieżącego poziomu i łącząc wyniki wywołaniem join().

Wynik uzyskany w puli ForkJoinPool został zweryfikowany za pomocą sekwencyjnego przejścia Files.walk, potwierdzając stuprocentową zgodność co do pojedynczego bajta.

*Rysunek 1. Zliczanie rozmiaru katalogu oraz podkatalogów za pomocą ForkJoinPool.*

### 2. Algorytm Fork/Join – sortowanie przez scalanie (MergeSort)
W podpunkcie 1b zaimplementowano klasę MergeSortTask rozszerzającą RecursiveTask<int[]>, realizującą podział tablicy zawsze wtedy, gdy jej długość przekracza dwa elementy. Po sortowaniu podtablic elementy łączone były w posortowany wynikowy wektor w metodzie merge().

Poprawność sortowania potwierdzono zarówno na krótkiej tablicy pokazowej, jak i w teście porównawczym z metodą Arrays.sort na zbiorze 20 000 losowych liczb całkowitych.

*Rysunek 2. Równoległe sortowanie tablicy algorytmem ForkJoin MergeSort.*

### 3. Symulacja windy – metody synchronizowane
W podpunkcie 2a (wariant pierwszy) opracowano klasę SynchronizedElevator z synchronizowaną metodą ride(...), gwarantującą wyłączny dostęp jednego pasażera do kabiny windy na czas przemieszczenia między piętrami.

Pięć wątków użytkowników wykonało łącznie dziesięć przejazdów bez kolizji stanu piętra ani utraty licznika kursów.

*Rysunek 3. Działanie windy współdzielonej przez wielu użytkowników przy użyciu metod synchronized.*

### 4. Symulacja windy – wzorzec Aktywny Obiekt z priorytetami
W podpunkcie 2a (wariant drugi) zrealizowano architekturę Aktywnego Obiektu złożoną z pośrednika ActiveElevator, żądań RideRequest implementujących interfejs Comparable, priorytetowej kolejki aktywacji PriorityBlockingQueue, dedykowanego wątku planisty oraz sługi ElevatorServant zwracającego wynik przez obiekt Future.

Dodanie priorytetów (HIGH, NORMAL, LOW) z dodatkowym licznikiem kolejności FIFO sprawiło, że zgłoszenia pilne zostały obsłużone przed oczekującymi zadaniami o niższym priorytecie.

*Rysunek 4. Kolejkowanie priorytetowe zadań windy we wzorcu Aktywny Obiekt.*

### 5. Symulacja drukarki – metody synchronizowane
W podpunkcie 2b (wariant pierwszy) utworzono program SynchronizedPrinterDemo, w którym pięciu użytkowników zlecało wydruki wielostronicowe poprzez synchronizowaną metodę printDocument(...).

Sekwencyjny dostęp do monitora zapewnił niepodzielność wydruku każdego dokumentu oraz poprawną sumę wszystkich dziesięciu zadań.

*Rysunek 5. Kolejkowanie wydruków wielu użytkowników z użyciem metody synchronized.*

### 6. Symulacja drukarki – wzorzec Aktywny Obiekt z priorytetami
W podpunkcie 2b (wariant drugi) zastosowano wzorzec Aktywny Obiekt z priorytetami URGENT, NORMAL oraz BACKGROUND w kolejce PriorityBlockingQueue. Wprowadzenie priorytetów w programach wielowątkowych polega na enkapsulacji wywołania w obiekcie żądania implementującym Comparable i wykorzystaniu priorytetowej kolejki aktywacji po stronie planisty lub własnej kolejki warunkowej opartej na wait() i notifyAll() w rozwiązaniu monitorowym.

Pilne dokumenty wyprzedziły oczekujące wydruki o niższym priorytecie, a klienci odbierali potwierdzenia asynchronicznie za pomocą obiektów Future.

*Rysunek 6. Obsługa priorytetów zadań drukarki we wzorcu Aktywny Obiekt.*

### 7. Klient i serwer banku – porównanie wariantów wielowątkowych
W podpunkcie 3a zaimplementowano aplikację BankComparisonDemo wzorowaną na architekturze serwera echa, obsługującą równoległe operacje BALANCE, DEPOSIT, WITHDRAW oraz TRANSFER z uporządkowanym blokowaniem par kont zapobiegającym zakleszczeniom.

Porównano pięć strategii wykonawczych dla dwunastu równoczesnych klientów: TheSameThread i SingleThreadPool wykonały żądania sekwencyjnie (~1300 ms), FixedThreadPool(3) przyspieszył obsługę około trzykrotnie (~437 ms), natomiast OtherThread i CachedThreadPool zrealizowały wszystkie zlecenia równolegle (~110 ms), zachowując spójną sumę środków w banku równą 4300.

*Rysunek 7. Zestawienie czasów obsługi klientów dla pięciu wariantów serwera bankowego.*

### 8. Klient i serwer sklepu – porównanie wariantów wielowątkowych
W podpunkcie 3b opracowano program ShopComparisonDemo z synchronizowanym stanem magazynowym produktów (Laptop, Monitor, Mysz) chronionym przed równoczesnym nadpisaniem i sprzedażą poniżej zera.

Przeprowadzone testy dla pięciu wariantów puli wątków potwierdziły analogiczną skalowalność czasową (od ~1300 ms w trybie jednowątkowym do ~110 ms w trybie wielowątkowym) przy zachowaniu pełnego niezmiennika magazynu i przychodu we wszystkich próbach.

*Rysunek 8. Porównanie pięciu wariantów wielowątkowych serwera sklepu internetowego.*

---

## 3. Kody źródłowe

### 1. zadanie1a - DirectorySizeForkJoinDemo.java
```java
package zadanie1a;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

class DirectorySizeTask extends RecursiveTask<Long> {
    private static final long serialVersionUID = 1L;
    private final transient Path directory;
    private final AtomicInteger dirCounter;
    private final AtomicInteger fileCounter;

    DirectorySizeTask(Path directory, AtomicInteger dirCounter, AtomicInteger fileCounter) {
        this.directory = directory;
        this.dirCounter = dirCounter;
        this.fileCounter = fileCounter;
    }

    @Override
    protected Long compute() {
        dirCounter.incrementAndGet();
        long localSum = 0L;
        List<DirectorySizeTask> subtasks = new ArrayList<>();

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory)) {
            for (Path entry : stream) {
                if (Files.isSymbolicLink(entry)) {
                    continue;
                }
                if (Files.isDirectory(entry, LinkOption.NOFOLLOW_LINKS)) {
                    DirectorySizeTask subtask = new DirectorySizeTask(entry, dirCounter, fileCounter);
                    subtask.fork();
                    subtasks.add(subtask);
                } else if (Files.isRegularFile(entry, LinkOption.NOFOLLOW_LINKS)) {
                    fileCounter.incrementAndGet();
                    localSum += Files.size(entry);
                }
            }
        } catch (IOException ignored) {
        }

        for (DirectorySizeTask subtask : subtasks) {
            localSum += subtask.join();
        }
        return localSum;
    }
}

public class DirectorySizeForkJoinDemo {

    private static Path resolveTargetDirectory(String[] args) {
        if (args.length > 0) {
            return Path.of(args[0]).toAbsolutePath().normalize();
        }
        Path cwd = Path.of("").toAbsolutePath().normalize();
        if (Files.isDirectory(cwd.resolve("Sprawozdanie 15"))) {
            return cwd;
        }
        if (Files.isDirectory(cwd.resolve("src/zadanie1a"))) {
            return cwd.getParent().normalize();
        }
        return cwd;
    }

    private static long sequentialSize(Path root) throws IOException {
        long total = 0L;
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path p : (Iterable<Path>) walk::iterator) {
                if (!Files.isSymbolicLink(p) && Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS)) {
                    total += Files.size(p);
                }
            }
        }
        return total;
    }

    public static void main(String[] args) throws IOException {
        System.out.println("Algorytm Fork / Join: zliczanie rozmiaru plikow w katalogu i podkatalogach\n");

        Path root = resolveTargetDirectory(args);
        AtomicInteger dirCounter = new AtomicInteger(0);
        AtomicInteger fileCounter = new AtomicInteger(0);

        long startFj = System.nanoTime();
        long forkJoinBytes;
        try (ForkJoinPool pool = new ForkJoinPool()) {
            forkJoinBytes = pool.invoke(new DirectorySizeTask(root, dirCounter, fileCounter));
        }
        long fjTimeMs = (System.nanoTime() - startFj) / 1_000_000L;

        long startSeq = System.nanoTime();
        long seqBytes = sequentialSize(root);
        long seqTimeMs = (System.nanoTime() - startSeq) / 1_000_000L;

        System.out.println("Przeszukany katalog:       " + root);
        System.out.println("Liczba katalogow:          " + dirCounter.get());
        System.out.println("Liczba plikow:             " + fileCounter.get());
        System.out.printf("Rozmiar Fork/Join:         %d B (%.2f MB) | czas: %d ms%n",
                forkJoinBytes, forkJoinBytes / (1024.0 * 1024.0), fjTimeMs);
        System.out.printf("Weryfikacja sekwencyjna:   %d B (%.2f MB) | czas: %d ms%n",
                seqBytes, seqBytes / (1024.0 * 1024.0), seqTimeMs);
        System.out.println("Zgodnosc wynikow:          " + (forkJoinBytes == seqBytes));
    }
}
```

### 2. zadanie1b - ForkJoinMergeSortDemo.java
```java
package zadanie1b;

import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;

class MergeSortTask extends RecursiveTask<int[]> {
    private static final long serialVersionUID = 1L;
    private final int[] array;

    MergeSortTask(int[] array) {
        this.array = array;
    }

    @Override
    protected int[] compute() {
        if (array.length <= 1) {
            return array.clone();
        }
        if (array.length == 2) {
            if (array[0] <= array[1]) {
                return new int[] { array[0], array[1] };
            }
            return new int[] { array[1], array[0] };
        }

        int mid = array.length / 2;
        MergeSortTask leftTask = new MergeSortTask(Arrays.copyOfRange(array, 0, mid));
        MergeSortTask rightTask = new MergeSortTask(Arrays.copyOfRange(array, mid, array.length));

        leftTask.fork();
        int[] rightSorted = rightTask.compute();
        int[] leftSorted = leftTask.join();

        return merge(leftSorted, rightSorted);
    }

    private static int[] merge(int[] left, int[] right) {
        int[] result = new int[left.length + right.length];
        int i = 0;
        int j = 0;
        int k = 0;
        while (i < left.length && j < right.length) {
            if (left[i] <= right[j]) {
                result[k++] = left[i++];
            } else {
                result[k++] = right[j++];
            }
        }
        while (i < left.length) {
            result[k++] = left[i++];
        }
        while (j < right.length) {
            result[k++] = right[j++];
        }
        return result;
    }
}

public class ForkJoinMergeSortDemo {

    public static void main(String[] args) {
        System.out.println("Algorytm Fork / Join: sortowanie przez scalanie (prog podzialu > 2)\n");

        int[] sample = { 42, 7, 19, 3, 88, 15, 1, 64, 23, 11, 5, 30 };
        System.out.println("Przyklad przed sortowaniem: " + Arrays.toString(sample));

        int[] large = new int[20_000];
        Random random = new Random(12345L);
        for (int i = 0; i < large.length; i++) {
            large[i] = random.nextInt(100_000);
        }
        int[] expected = large.clone();

        int[] sortedSample;
        int[] sortedLarge;
        long startFj = System.nanoTime();
        try (ForkJoinPool pool = new ForkJoinPool()) {
            sortedSample = pool.invoke(new MergeSortTask(sample));
            startFj = System.nanoTime();
            sortedLarge = pool.invoke(new MergeSortTask(large));
        }
        long fjTimeMs = (System.nanoTime() - startFj) / 1_000_000L;

        long startSeq = System.nanoTime();
        Arrays.sort(expected);
        long seqTimeMs = (System.nanoTime() - startSeq) / 1_000_000L;

        System.out.println("Przyklad po sortowaniu:    " + Arrays.toString(sortedSample));
        System.out.println("\nTest wydajnosci i poprawnosci dla " + large.length + " elementow:");
        System.out.println("Czas ForkJoin MergeSort:   " + fjTimeMs + " ms");
        System.out.println("Czas Arrays.sort (sekw.):  " + seqTimeMs + " ms");
        System.out.println("Zgodnosc z Arrays.sort:    " + Arrays.equals(sortedLarge, expected));
    }
}
```

### 3. zadanie2a_sync - SynchronizedElevatorDemo.java
```java
package zadanie2a_sync;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

class SynchronizedElevator {
    private int currentFloor = 0;
    private int totalTrips = 0;

    public synchronized void ride(String passengerName, int fromFloor, int toFloor)
            throws InterruptedException {
        int moveToPickup = Math.abs(currentFloor - fromFloor);
        if (moveToPickup > 0) {
            Thread.sleep(moveToPickup * 15L);
        }
        currentFloor = fromFloor;

        int travelDistance = Math.abs(toFloor - fromFloor);
        if (travelDistance > 0) {
            Thread.sleep(travelDistance * 20L);
        }
        currentFloor = toFloor;
        totalTrips++;

        System.out.printf("[Winda-Sync] %-10s: pietro %2d -> %2d (przejazd #%d zakonczony)%n",
                passengerName, fromFloor, toFloor, totalTrips);
    }

    public synchronized int getCurrentFloor() {
        return currentFloor;
    }

    public synchronized int getTotalTrips() {
        return totalTrips;
    }
}

public class SynchronizedElevatorDemo {

    private static final int USER_COUNT = 5;
    private static final int RIDES_PER_USER = 2;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Symulacja windy: metody synchronizowane (synchronized)\n");

        SynchronizedElevator elevator = new SynchronizedElevator();
        List<Thread> users = new ArrayList<>();

        for (int u = 1; u <= USER_COUNT; u++) {
            final String userName = "Osoba-" + u;
            Thread user = new Thread(() -> {
                ThreadLocalRandom rnd = ThreadLocalRandom.current();
                try {
                    for (int r = 0; r < RIDES_PER_USER; r++) {
                        int from = rnd.nextInt(0, 10);
                        int to = rnd.nextInt(0, 10);
                        while (to == from) {
                            to = rnd.nextInt(0, 10);
                        }
                        elevator.ride(userName, from, to);
                        Thread.sleep(rnd.nextInt(20, 60));
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }, userName);
            users.add(user);
            user.start();
        }

        for (Thread user : users) {
            user.join();
        }

        System.out.println("\nPodsumowanie: wykonano lacznie " + elevator.getTotalTrips()
                + " przejazdow | pietro koncowe: " + elevator.getCurrentFloor());
    }
}
```

### 4. zadanie2a_active - ActiveObjectElevatorDemo.java
```java
package zadanie2a_active;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.atomic.AtomicLong;

enum RidePriority {
    HIGH(3), NORMAL(2), LOW(1);

    final int level;

    RidePriority(int level) {
        this.level = level;
    }
}

class ElevatorServant {
    private int currentFloor = 0;
    private int completedTrips = 0;

    public String executeRide(String passenger, int fromFloor, int toFloor, RidePriority priority)
            throws InterruptedException {
        int moveToPickup = Math.abs(currentFloor - fromFloor);
        if (moveToPickup > 0) {
            Thread.sleep(moveToPickup * 12L);
        }
        currentFloor = fromFloor;

        int travelFloors = Math.abs(toFloor - fromFloor);
        if (travelFloors > 0) {
            Thread.sleep(travelFloors * 15L);
        }
        currentFloor = toFloor;
        completedTrips++;

        return String.format("Przejazd #%02d [%-6s] %-10s: %2d -> %2d",
                completedTrips, priority, passenger, fromFloor, toFloor);
    }

    public int getCompletedTrips() {
        return completedTrips;
    }
}

class RideRequest implements Comparable<RideRequest> {
    private static final AtomicLong SEQUENCE = new AtomicLong(0);

    private final long seqNum;
    private final String passenger;
    private final int fromFloor;
    private final int toFloor;
    private final RidePriority priority;
    private final CompletableFuture<String> future;
    private final boolean poisonPill;

    RideRequest(String passenger, int fromFloor, int toFloor, RidePriority priority,
                CompletableFuture<String> future, boolean poisonPill) {
        this.seqNum = SEQUENCE.incrementAndGet();
        this.passenger = passenger;
        this.fromFloor = fromFloor;
        this.toFloor = toFloor;
        this.priority = priority;
        this.future = future;
        this.poisonPill = poisonPill;
    }

    boolean isPoisonPill() {
        return poisonPill;
    }

    void executeOn(ElevatorServant servant) {
        try {
            String result = servant.executeRide(passenger, fromFloor, toFloor, priority);
            System.out.println("[Winda-AO] " + result);
            future.complete(result);
        } catch (Exception e) {
            future.completeExceptionally(e);
        }
    }

    @Override
    public int compareTo(RideRequest other) {
        if (this.poisonPill != other.poisonPill) {
            return this.poisonPill ? 1 : -1;
        }
        int cmp = Integer.compare(other.priority.level, this.priority.level);
        if (cmp != 0) {
            return cmp;
        }
        return Long.compare(this.seqNum, other.seqNum);
    }
}

class ActiveElevator {
    private final PriorityBlockingQueue<RideRequest> activationQueue = new PriorityBlockingQueue<>();
    private final ElevatorServant servant = new ElevatorServant();
    private final Thread schedulerThread;

    ActiveElevator() {
        schedulerThread = new Thread(() -> {
            try {
                while (true) {
                    RideRequest req = activationQueue.take();
                    if (req.isPoisonPill()) {
                        break;
                    }
                    req.executeOn(servant);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Elevator-Scheduler");
        schedulerThread.start();
    }

    public Future<String> requestRide(String passenger, int fromFloor, int toFloor, RidePriority priority) {
        CompletableFuture<String> future = new CompletableFuture<>();
        activationQueue.put(new RideRequest(passenger, fromFloor, toFloor, priority, future, false));
        return future;
    }

    public int shutdownAndAwait() throws InterruptedException {
        activationQueue.put(new RideRequest("STOP", 0, 0, RidePriority.LOW, new CompletableFuture<>(), true));
        schedulerThread.join();
        return servant.getCompletedTrips();
    }
}

public class ActiveObjectElevatorDemo {

    public static void main(String[] args) throws Exception {
        System.out.println("Symulacja windy: wzorzec Aktywny Obiekt z priorytetami zadan\n");

        ActiveElevator elevator = new ActiveElevator();
        List<Future<String>> futures = new ArrayList<>();

        futures.add(elevator.requestRide("Piotr", 0, 8, RidePriority.NORMAL));
        futures.add(elevator.requestRide("Marek", 1, 5, RidePriority.LOW));
        futures.add(elevator.requestRide("Serwis-1", 9, 0, RidePriority.HIGH));
        futures.add(elevator.requestRide("Anna", 2, 7, RidePriority.NORMAL));
        futures.add(elevator.requestRide("VIP-2", 0, 10, RidePriority.HIGH));
        futures.add(elevator.requestRide("Kasia", 3, 1, RidePriority.LOW));
        futures.add(elevator.requestRide("Tomek", 4, 9, RidePriority.NORMAL));

        System.out.println("[Klienci] Wyslano asynchronicznie " + futures.size() + " zadan do kolejki aktywacji.\n");

        for (Future<String> f : futures) {
            f.get();
        }

        int total = elevator.shutdownAndAwait();
        System.out.println("\nPodsumowanie: Aktywny Obiekt zrealizowal " + total + " przejazdow z uwzglednieniem priorytetow.");
    }
}
```

### 5. zadanie2b_sync - SynchronizedPrinterDemo.java
```java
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
```

### 6. zadanie2b_active - ActiveObjectPrinterDemo.java
```java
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
```

### 7. zadanie3a_bank - BankComparisonDemo.java
```java
package zadanie3a_bank;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

interface SimpleExecutorService extends ExecutorService {
    @Override
    default List<Runnable> shutdownNow() { throw new UnsupportedOperationException(); }
    @Override
    default boolean isShutdown() { throw new UnsupportedOperationException(); }
    @Override
    default boolean isTerminated() { throw new UnsupportedOperationException(); }
    @Override
    default boolean awaitTermination(long timeout, TimeUnit unit) { throw new UnsupportedOperationException(); }
    @Override
    default <T> Future<T> submit(Callable<T> task) { throw new UnsupportedOperationException(); }
    @Override
    default <T> Future<T> submit(Runnable task, T result) { throw new UnsupportedOperationException(); }
    @Override
    default Future<?> submit(Runnable task) { throw new UnsupportedOperationException(); }
    @Override
    default <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> tasks) { throw new UnsupportedOperationException(); }
    @Override
    default <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> tasks, long timeout, TimeUnit unit) { throw new UnsupportedOperationException(); }
    @Override
    default <T> T invokeAny(Collection<? extends Callable<T>> tasks) throws ExecutionException { throw new UnsupportedOperationException(); }
    @Override
    default <T> T invokeAny(Collection<? extends Callable<T>> tasks, long timeout, TimeUnit unit) throws TimeoutException { throw new UnsupportedOperationException(); }
}

class SameThreadExecutor implements SimpleExecutorService {
    @Override
    public void execute(Runnable command) {
        command.run();
    }

    @Override
    public void shutdown() {
    }
}

class OtherThreadExecutor implements SimpleExecutorService {
    private final Set<Thread> threads = new HashSet<>();

    @Override
    public synchronized void execute(Runnable command) {
        Thread t = new Thread(command);
        threads.add(t);
        t.start();
    }

    @Override
    public synchronized void shutdown() {
        for (Thread t : threads) {
            if (t.isAlive()) {
                t.interrupt();
            }
        }
    }
}

class BankAccount {
    final String id;
    private long balance;

    BankAccount(String id, long initialBalance) {
        this.id = id;
        this.balance = initialBalance;
    }

    synchronized long getBalance() {
        return balance;
    }

    synchronized void deposit(long amount) {
        balance += amount;
    }

    synchronized boolean withdraw(long amount) {
        if (balance < amount) {
            return false;
        }
        balance -= amount;
        return true;
    }
}

class BankLedger {
    private final Map<String, BankAccount> accounts = new ConcurrentHashMap<>();

    BankLedger(int accountCount, long initialBalance) {
        for (int i = 1; i <= accountCount; i++) {
            String id = "ACC-" + i;
            accounts.put(id, new BankAccount(id, initialBalance));
        }
    }

    public String processCommand(String request) {
        String[] parts = request.trim().split("\\s+");
        if (parts.length < 2) {
            return "ERR INVALID_REQUEST";
        }
        String cmd = parts[0].toUpperCase(Locale.ROOT);
        BankAccount acc = accounts.get(parts[1]);
        if (acc == null) {
            return "ERR UNKNOWN_ACCOUNT";
        }

        switch (cmd) {
            case "BALANCE":
                return "OK BALANCE " + acc.getBalance();
            case "DEPOSIT": {
                long amount = Long.parseLong(parts[2]);
                acc.deposit(amount);
                return "OK DEPOSIT " + acc.getBalance();
            }
            case "WITHDRAW": {
                long amount = Long.parseLong(parts[2]);
                return acc.withdraw(amount)
                        ? "OK WITHDRAW " + acc.getBalance()
                        : "ERR INSUFFICIENT_FUNDS " + acc.getBalance();
            }
            case "TRANSFER": {
                BankAccount target = accounts.get(parts[2]);
                long amount = Long.parseLong(parts[3]);
                if (target == null) {
                    return "ERR UNKNOWN_TARGET";
                }
                BankAccount first = acc.id.compareTo(target.id) <= 0 ? acc : target;
                BankAccount second = first == acc ? target : acc;
                synchronized (first) {
                    synchronized (second) {
                        if (!acc.withdraw(amount)) {
                            return "ERR INSUFFICIENT_FUNDS";
                        }
                        target.deposit(amount);
                        return String.format("OK TRANSFER %s->%s (%d)", acc.id, target.id, amount);
                    }
                }
            }
            default:
                return "ERR UNKNOWN_CMD";
        }
    }

    public long totalBankFunds() {
        long sum = 0L;
        for (BankAccount acc : accounts.values()) {
            sum += acc.getBalance();
        }
        return sum;
    }
}

class BankRequestTask implements Runnable {
    private final Socket socket;
    private final BankLedger ledger;
    private final CountDownLatch completedLatch;

    BankRequestTask(Socket socket, BankLedger ledger, CountDownLatch completedLatch) {
        this.socket = socket;
        this.ledger = ledger;
        this.completedLatch = completedLatch;
    }

    @Override
    public void run() {
        try (Socket s = socket;
             BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(s.getOutputStream(), true, StandardCharsets.UTF_8)) {
            String line = in.readLine();
            TimeUnit.MILLISECONDS.sleep(100);
            String response = line != null ? ledger.processCommand(line) : "ERR EMPTY";
            out.println(response);
        } catch (Exception e) {
            Thread.currentThread().interrupt();
        } finally {
            completedLatch.countDown();
        }
    }
}

class BankServer implements Runnable {
    private final ServerSocket serverSocket;
    private final ExecutorService executor;
    private final BankLedger ledger;
    private final int expectedClients;
    private final CountDownLatch completedLatch;

    BankServer(ExecutorService executor, BankLedger ledger, int expectedClients) throws IOException {
        this.serverSocket = new ServerSocket(0);
        this.executor = executor;
        this.ledger = ledger;
        this.expectedClients = expectedClients;
        this.completedLatch = new CountDownLatch(expectedClients);
    }

    int getPort() {
        return serverSocket.getLocalPort();
    }

    @Override
    public void run() {
        try {
            for (int i = 0; i < expectedClients; i++) {
                Socket client = serverSocket.accept();
                executor.execute(new BankRequestTask(client, ledger, completedLatch));
            }
            completedLatch.await();
        } catch (Exception e) {
            Thread.currentThread().interrupt();
        } finally {
            executor.shutdown();
            try {
                serverSocket.close();
            } catch (IOException ignored) {
            }
        }
    }
}

public class BankComparisonDemo {

    private static final int CLIENT_COUNT = 12;
    private static final int ACCOUNT_COUNT = 4;
    private static final long INITIAL_BALANCE = 1000L;

    interface ExecutorFactory {
        ExecutorService create();
    }

    public static void main(String[] args) throws Exception {
        System.out.println("Porownanie wariantow serwera bankowego (klient-serwer TCP, " + CLIENT_COUNT + " klientow)\n");

        List<Map.Entry<String, ExecutorFactory>> variants = List.of(
                Map.entry("1. TheSameThread", SameThreadExecutor::new),
                Map.entry("2. OtherThread", OtherThreadExecutor::new),
                Map.entry("3. SingleThreadPool", Executors::newSingleThreadExecutor),
                Map.entry("4. CachedThreadPool", Executors::newCachedThreadPool),
                Map.entry("5. FixedThreadPool(3)", () -> Executors.newFixedThreadPool(3))
        );

        List<String> summaryLines = new ArrayList<>();
        for (Map.Entry<String, ExecutorFactory> entry : variants) {
            String result = runVariant(entry.getKey(), entry.getValue().create());
            summaryLines.add(result);
        }

        System.out.println("=== TABELA POROWNAWCZA SERWERA BANKU ===");
        for (String line : summaryLines) {
            System.out.println(line);
        }
    }

    private static String runVariant(String label, ExecutorService serverExecutor) throws Exception {
        BankLedger ledger = new BankLedger(ACCOUNT_COUNT, INITIAL_BALANCE);
        BankServer server = new BankServer(serverExecutor, ledger, CLIENT_COUNT);
        int port = server.getPort();
        Thread serverThread = new Thread(server, "BankServer-" + label);
        serverThread.start();

        ExecutorService clientPool = Executors.newCachedThreadPool();
        AtomicInteger okResponses = new AtomicInteger(0);
        Instant start = Instant.now();

        for (int i = 0; i < CLIENT_COUNT; i++) {
            final int id = i;
            clientPool.execute(() -> {
                String cmd;
                if (id % 3 == 0) {
                    cmd = "DEPOSIT ACC-1 100";
                } else if (id % 3 == 1) {
                    cmd = "TRANSFER ACC-1 ACC-2 50";
                } else {
                    cmd = "WITHDRAW ACC-3 25";
                }
                try (Socket socket = new Socket("localhost", port);
                     PrintWriter out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                     BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                    out.println(cmd);
                    String resp = in.readLine();
                    if (resp != null && resp.startsWith("OK")) {
                        okResponses.incrementAndGet();
                    }
                    if (id < 3) {
                        System.out.printf("  [%s | Klient-%d] %s => %s%n", label, id + 1, cmd, resp);
                    }
                } catch (IOException e) {
                    e.printStackTrace();
                }
            });
        }

        clientPool.shutdown();
        clientPool.awaitTermination(10, TimeUnit.SECONDS);
        serverThread.join();

        long elapsedMs = Duration.between(start, Instant.now()).toMillis();
        long expectedFunds = ACCOUNT_COUNT * INITIAL_BALANCE + (4L * 100L) - (4L * 25L);
        long actualFunds = ledger.totalBankFunds();

        return String.format("%-24s | Czas: %4d ms | OK: %2d/%d | Suma w banku: %d (oczekiwana: %d)",
                label, elapsedMs, okResponses.get(), CLIENT_COUNT, actualFunds, expectedFunds);
    }
}
```

### 8. zadanie3b_shop - ShopComparisonDemo.java
```java
package zadanie3b_shop;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

interface SimpleExecutorService extends ExecutorService {
    @Override
    default List<Runnable> shutdownNow() { throw new UnsupportedOperationException(); }
    @Override
    default boolean isShutdown() { throw new UnsupportedOperationException(); }
    @Override
    default boolean isTerminated() { throw new UnsupportedOperationException(); }
    @Override
    default boolean awaitTermination(long timeout, TimeUnit unit) { throw new UnsupportedOperationException(); }
    @Override
    default <T> Future<T> submit(Callable<T> task) { throw new UnsupportedOperationException(); }
    @Override
    default <T> Future<T> submit(Runnable task, T result) { throw new UnsupportedOperationException(); }
    @Override
    default Future<?> submit(Runnable task) { throw new UnsupportedOperationException(); }
    @Override
    default <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> tasks) { throw new UnsupportedOperationException(); }
    @Override
    default <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> tasks, long timeout, TimeUnit unit) { throw new UnsupportedOperationException(); }
    @Override
    default <T> T invokeAny(Collection<? extends Callable<T>> tasks) throws ExecutionException { throw new UnsupportedOperationException(); }
    @Override
    default <T> T invokeAny(Collection<? extends Callable<T>> tasks, long timeout, TimeUnit unit) throws TimeoutException { throw new UnsupportedOperationException(); }
}

class SameThreadExecutor implements SimpleExecutorService {
    @Override
    public void execute(Runnable command) {
        command.run();
    }

    @Override
    public void shutdown() {
    }
}

class OtherThreadExecutor implements SimpleExecutorService {
    private final Set<Thread> threads = new HashSet<>();

    @Override
    public synchronized void execute(Runnable command) {
        Thread t = new Thread(command);
        threads.add(t);
        t.start();
    }

    @Override
    public synchronized void shutdown() {
        for (Thread t : threads) {
            if (t.isAlive()) {
                t.interrupt();
            }
        }
    }
}

class ProductItem {
    final String name;
    final int price;
    private int stock;
    private int sold;

    ProductItem(String name, int price, int stock) {
        this.name = name;
        this.price = price;
        this.stock = stock;
    }

    synchronized String buy(int quantity) {
        if (quantity <= 0) {
            return "ERR INVALID_QTY";
        }
        if (stock < quantity) {
            return String.format("ERR OUT_OF_STOCK %s (stan=%d)", name, stock);
        }
        stock -= quantity;
        sold += quantity;
        return String.format("OK BOUGHT %s x%d (koszt=%d, pozostalo=%d)",
                name, quantity, quantity * price, stock);
    }

    synchronized int getStock() {
        return stock;
    }

    synchronized int getSold() {
        return sold;
    }
}

class ShopInventory {
    private final Map<String, ProductItem> catalog = new ConcurrentHashMap<>();

    ShopInventory() {
        catalog.put("Laptop", new ProductItem("Laptop", 3000, 6));
        catalog.put("Monitor", new ProductItem("Monitor", 900, 10));
        catalog.put("Mysz", new ProductItem("Mysz", 100, 15));
    }

    public String handleRequest(String request) {
        String[] parts = request.trim().split("\\s+");
        if (parts.length == 0) {
            return "ERR EMPTY";
        }
        String cmd = parts[0].toUpperCase(Locale.ROOT);
        if ("LIST".equals(cmd)) {
            StringBuilder sb = new StringBuilder("OK LIST");
            for (ProductItem item : catalog.values()) {
                sb.append(" ").append(item.name).append("=").append(item.getStock());
            }
            return sb.toString();
        }
        if ("BUY".equals(cmd) && parts.length == 3) {
            ProductItem item = catalog.get(parts[1]);
            if (item == null) {
                return "ERR UNKNOWN_PRODUCT";
            }
            int qty = Integer.parseInt(parts[2]);
            return item.buy(qty);
        }
        return "ERR UNKNOWN_CMD";
    }

    public int totalRemaining() {
        int sum = 0;
        for (ProductItem item : catalog.values()) {
            sum += item.getStock();
        }
        return sum;
    }

    public int totalSold() {
        int sum = 0;
        for (ProductItem item : catalog.values()) {
            sum += item.getSold();
        }
        return sum;
    }

    public long totalRevenue() {
        long rev = 0L;
        for (ProductItem item : catalog.values()) {
            rev += (long) item.getSold() * item.price;
        }
        return rev;
    }
}

class ShopOrderTask implements Runnable {
    private final Socket socket;
    private final ShopInventory inventory;
    private final CountDownLatch completedLatch;

    ShopOrderTask(Socket socket, ShopInventory inventory, CountDownLatch completedLatch) {
        this.socket = socket;
        this.inventory = inventory;
        this.completedLatch = completedLatch;
    }

    @Override
    public void run() {
        try (Socket s = socket;
             BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(s.getOutputStream(), true, StandardCharsets.UTF_8)) {
            String req = in.readLine();
            TimeUnit.MILLISECONDS.sleep(100);
            String resp = req != null ? inventory.handleRequest(req) : "ERR EMPTY";
            out.println(resp);
        } catch (Exception e) {
            Thread.currentThread().interrupt();
        } finally {
            completedLatch.countDown();
        }
    }
}

class ShopServer implements Runnable {
    private final ServerSocket serverSocket;
    private final ExecutorService executor;
    private final ShopInventory inventory;
    private final int expectedClients;
    private final CountDownLatch completedLatch;

    ShopServer(ExecutorService executor, ShopInventory inventory, int expectedClients) throws IOException {
        this.serverSocket = new ServerSocket(0);
        this.executor = executor;
        this.inventory = inventory;
        this.expectedClients = expectedClients;
        this.completedLatch = new CountDownLatch(expectedClients);
    }

    int getPort() {
        return serverSocket.getLocalPort();
    }

    @Override
    public void run() {
        try {
            for (int i = 0; i < expectedClients; i++) {
                Socket client = serverSocket.accept();
                executor.execute(new ShopOrderTask(client, inventory, completedLatch));
            }
            completedLatch.await();
        } catch (Exception e) {
            Thread.currentThread().interrupt();
        } finally {
            executor.shutdown();
            try {
                serverSocket.close();
            } catch (IOException ignored) {
            }
        }
    }
}

public class ShopComparisonDemo {

    private static final int CLIENT_COUNT = 12;
    private static final int INITIAL_TOTAL_STOCK = 31;

    interface ExecutorFactory {
        ExecutorService create();
    }

    public static void main(String[] args) throws Exception {
        System.out.println("Porownanie wariantow serwera sklepu (klient-serwer TCP, " + CLIENT_COUNT + " klientow)\n");

        List<Map.Entry<String, ExecutorFactory>> variants = List.of(
                Map.entry("1. TheSameThread", SameThreadExecutor::new),
                Map.entry("2. OtherThread", OtherThreadExecutor::new),
                Map.entry("3. SingleThreadPool", Executors::newSingleThreadExecutor),
                Map.entry("4. CachedThreadPool", Executors::newCachedThreadPool),
                Map.entry("5. FixedThreadPool(3)", () -> Executors.newFixedThreadPool(3))
        );

        List<String> summaryLines = new ArrayList<>();
        for (Map.Entry<String, ExecutorFactory> entry : variants) {
            summaryLines.add(runVariant(entry.getKey(), entry.getValue().create()));
        }

        System.out.println("=== TABELA POROWNAWCZA SERWERA SKLEPU ===");
        for (String line : summaryLines) {
            System.out.println(line);
        }
    }

    private static String runVariant(String label, ExecutorService serverExecutor) throws Exception {
        ShopInventory inventory = new ShopInventory();
        ShopServer server = new ShopServer(serverExecutor, inventory, CLIENT_COUNT);
        int port = server.getPort();
        Thread serverThread = new Thread(server, "ShopServer-" + label);
        serverThread.start();

        ExecutorService clientPool = Executors.newCachedThreadPool();
        AtomicInteger successfulPurchases = new AtomicInteger(0);
        Instant start = Instant.now();

        for (int i = 0; i < CLIENT_COUNT; i++) {
            final int id = i;
            clientPool.execute(() -> {
                String cmd;
                if (id % 3 == 0) {
                    cmd = "BUY Laptop 2";
                } else if (id % 3 == 1) {
                    cmd = "BUY Monitor 1";
                } else {
                    cmd = "BUY Mysz 2";
                }
                try (Socket socket = new Socket("localhost", port);
                     PrintWriter out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                     BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                    out.println(cmd);
                    String resp = in.readLine();
                    if (resp != null && resp.startsWith("OK")) {
                        successfulPurchases.incrementAndGet();
                    }
                    if (id < 4) {
                        System.out.printf("  [%s | Klient-%d] %s => %s%n", label, id + 1, cmd, resp);
                    }
                } catch (IOException e) {
                    e.printStackTrace();
                }
            });
        }

        clientPool.shutdown();
        clientPool.awaitTermination(10, TimeUnit.SECONDS);
        serverThread.join();

        long elapsedMs = Duration.between(start, Instant.now()).toMillis();
        int remaining = inventory.totalRemaining();
        int sold = inventory.totalSold();
        boolean invariantOk = (remaining + sold == INITIAL_TOTAL_STOCK);

        return String.format("%-24s | Czas: %4d ms | Zakupy OK: %2d/%d | Sprzedano: %d | Stan: %d | Przychod: %d zl | Invariant=%s",
                label, elapsedMs, successfulPurchases.get(), CLIENT_COUNT, sold, remaining, inventory.totalRevenue(), invariantOk);
    }
}
```
