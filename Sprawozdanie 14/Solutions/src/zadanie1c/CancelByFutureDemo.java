package zadanie1c;

import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public class CancelByFutureDemo {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Anulowanie zadania za pomoca interfejsu Future\n");

        ExecutorService executor = Executors.newSingleThreadExecutor();
        Callable<Long> longTask = () -> {
            long total = 0;
            System.out.println("[Zadanie Future] Rozpoczecie obliczen...");
            try {
                for (int i = 1; i <= 20; i++) {
                    total += i * 10L;
                    System.out.println("[Zadanie Future] Etap " + i + " zakonczony");
                    TimeUnit.MILLISECONDS.sleep(150);
                }
            } catch (InterruptedException e) {
                System.out.println("[Zadanie Future] Przerwane przez Future.cancel(true) - czyszczenie zasobow");
                Thread.currentThread().interrupt();
            }
            return total;
        };

        Future<Long> future = executor.submit(longTask);
        TimeUnit.MILLISECONDS.sleep(520);

        boolean cancelled = future.cancel(true);
        System.out.println("[Glowny] Wywolano future.cancel(true) -> wynik=" + cancelled);
        System.out.println("[Glowny] isCancelled=" + future.isCancelled() + ", isDone=" + future.isDone());

        try {
            Long result = future.get();
            System.out.println("[Glowny] Wynik zadania: " + result);
        } catch (CancellationException e) {
            System.out.println("[Glowny] Przechwycono CancellationException przy wywolaniu future.get()");
        } catch (ExecutionException e) {
            System.out.println("[Glowny] Blad wykonania: " + e.getCause());
        } finally {
            executor.shutdown();
            executor.awaitTermination(2, TimeUnit.SECONDS);
        }

        System.out.println("Egzekutor zamkniety.");
    }
}
