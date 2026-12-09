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
