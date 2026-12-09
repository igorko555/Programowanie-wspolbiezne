# Programowanie Współbieżne

**Autor:** Ihor Namachynskyi  
**Grupa:** 3ID11B  
**Uczelnia:** Politechnika Świętokrzyska  
**Wydział:** Elektrotechniki, Automatyki i Informatyki  

---

## 📌 Opis Projektu
Niniejsze repozytorium zawiera kompletne rozwiązania zadań laboratoryjnych oraz oficjalne sprawozdania z przedmiotu **Programowanie Współbieżne** w środowisku **.NET 8.0 / C#** (Laboratoria 3–10) oraz **Java / JDK 21** (Laboratoria 11–15).

Każdy moduł laboratoryjny zawiera:
1. **Działający i skompilowany kod źródłowy (.cs, .csproj, .sln lub .java z konfiguracją IntelliJ IDEA)** — z zachowaniem pełnej izolacji punktów (każde zadanie posiada własny punkt wejścia i może być uruchamiane niezależnie). Wszystkie pliki rozwiązań są czyste (zero komentarzy technicznych w kodzie).
2. **KODY_Z_POYASNYENNYAMI_UA.txt** — szczegółowe objaśnienia każdego wiersza kodu w języku ukraińskim wraz z pytaniami obronnymi i odpowiedziami do kolokwium/obrony.
3. **Oficjalne Sprawozdania w formacie DOCX**:
   - Wersja z szarym tłem bloków kodu (`3ID11B_NAMACHYNSKYI_IHOR_LAB[Nr].docx` / `Sprawozdanie_[Nr]_SzareTlo.docx`).
   - Wersja z białym tłem (`3ID11B_HIZHOVSKYI_ARTEM_LAB[Nr].docx` / `Sprawozdanie_[Nr]_BialeTlo.docx`).
4. **Materiały źródłowe** — oficjalne instrukcje PDF do laboratoriów, przykładowe kody bazowe oraz slajdy wykładowe.

---

## 📂 Spis Laboratoriów

---

## 🔷 Część I — .NET 8.0 / C# (Sprawozdania 3–10)

### [Sprawozdanie 3](./Sprawozdanie%203/) — Delegaty, Zdarzenia i Timery
- **Punkt 1:** Delegaty jedno- i wieloargumentowe, delegaty wbudowane (`Action`, `Func`, `Predicate`).
- **Punkt 2–5 (SimpleEvent):** Zdarzenia (`event Action`), subskrypcja, odsubskrybowanie i model zdarzeniowy (`Alarm`).
- **Punkt 6–7 (TimerExample):** Różnice i zastosowanie timerów wielowątkowych (`System.Threading.Timer`) vs komponentowych (`System.Timers.Timer`).

### [Sprawozdanie 4](./Sprawozdanie%204/) — Wątki i Podstawowe Prymitywy Synchronizacji
- **Punkt 2–4:** Problem Producenta i Konsumenta na pojedynczym buforze i buforze kołowym.
- **Punkt 5 (Spotkania):** Synchronizacja spotkania dwóch wątków w określonym punkcie (`AutoResetEvent`).
- **Punkt 6 (SynchroWait):** Sygnalizacja i koordynacja wątków z wykorzystaniem `ManualResetEvent`.
- **Punkt 7 (MuteksyIReszta):** Kompleksowy benchmark wydajności mechanizmów synchronizacji (`lock` vs `Monitor` vs `SemaphoreSlim` vs `Mutex`).

### [Sprawozdanie 5](./Sprawozdanie%205/) — Bezpieczeństwo Wątkowe w Kolekcjach i Buforowanie Producent-Konsument
- **Punkt 1 (UnsafeCollection):** Wyścigi wątkowe w standardowych kolekcjach (`List<T>` vs `lock` vs `ConcurrentBag<T>`).
- **Punkt 2 (UniqueCollection):** Gwarantowanie unikalności kluczy: wyścig TOCTOU w `ConcurrentBag` vs ochrona `lock` vs atomowe metody `ConcurrentDictionary<TKey, TValue>`.
- **Punkt 3 (ProducerConsumerQ):** Bufor kolejkowy: `ConcurrentQueue<T>` z pętlą ponowień `TryDequeue` vs synchronizacja semaforem `SemaphoreSlim`.
- **Punkt 4 (BlockingCollection):** Ograniczony bufor FIFO z metodami blokującymi `Add` i `Take` oraz sygnalizacją `CompleteAdding`.

### [Sprawozdanie 6](./Sprawozdanie%206/) — Bariery Synchronizacyjne oraz Wielowątkowość w GUI (WPF)
- **Punkt 1 (Barriers):** Równoległa ewaluacja populacji algorytmu genetycznego (GA) z podwójną barierą fazową `System.Threading.Barrier` (`SignalAndWait`) dla 16 wątków.
- **Punkt 2 (Monitory):** Własna implementacja bariery synchronizacyjnej (`MonitorBarrier`) oparta na `Monitor.Wait` i `Monitor.PulseAll` z atomowym licznikiem wątków i fazami.
- **Punkt 3 (WPFThreads):** Wielowątkowość w aplikacjach WPF: ochrona bufora `BlockingCollection`, dynamiczna regulacja prędkości suwakami i bezpieczna aktualizacja kontrolek UI przez `Dispatcher.Invoke`.

### [Sprawozdanie 7](./Sprawozdanie%207/) — Task Parallel Library (TPL) i Animacje Wielowątkowe
- **Punkt 1–6:** Podstawy `Task`, `Task.Run`, `Task.WaitAll`, `Task.WhenAll`, obsługa wyjątków `AggregateException`.
- **Punkt 7 (Snow):** Wielowątkowa symulacja opadów śniegu w konsoli z synchronizacją bufora ekranu (`Console.SetCursorPosition`, `ThreadPool`).

### [Sprawozdanie 8](./Sprawozdanie%208/) — Zaawansowane Aspekty TPL i Przetwarzanie Potokowe
- **Punkt 1 (LabTask1):** Łańcuchy kontynuacji i pomiar zysku wydajnościowego z flagą `TaskContinuationOptions.ExecuteSynchronously` (100 000 zadań, średnia z 5 prób).
- **Punkt 2 (LabTask1):** Wpływ `ExecuteSynchronously` na zadania obciążające procesor z funkcją `DoPointlessMess()`.
- **Punkt 3 (LabTask1):** Przekazywanie wartości w łańcuchu zadań potoku (`Task<double>`, parametr `aa`, właściwość `ant.Result`).
- **Punkt 4 (FibonacciTask):** Potokowe obliczanie wyrazów ciągu Fibonacciego na typie arytmetyki o dowolnej precyzji `BigInteger` i `Tuple<BigInteger, BigInteger>` (20 000 ogniw potoku vs pętla sekwencyjna).
- **Punkt 5 (PrimesTask):** Wielowątkowe sito liczb pierwszych w zakresie 0..10 000 000 z dekompozycją zakresu na `Environment.ProcessorCount` i scalaniem cząstkowych wyników przez `Task.Factory.ContinueWhenAll()` (ponad 4x przyspieszenia wielowątkowego).
- **Punkt 6 (PrimesTask):** Nowoczesny asynchroniczny generator liczb pierwszych — klasa statyczna `PrimesGenerator` z metodą TAP `FindPrimesAsync`, `await Task.WhenAll()` i zapytaniem LINQ `SelectMany`.

### [Sprawozdanie 9](./Sprawozdanie%209/) — Kooperatywne Anulowanie, Raportowanie Postępu w TPL oraz Przetwarzanie Równoległe PLINQ
- **Punkt 1 (TaskAdvanced):** Podstawowa metoda asynchroniczna `calculateSomethingAsync` z symulacją obciążenia CPU (`Thread.SpinWait`) i generowaniem liczb pseudolosowych (`Random.Shared`).
- **Punkt 2 (TaskAdvanced):** Asynchroniczne raportowanie postępu za pomocą interfejsu `IProgress<(int current, int total)>` i klasy `Progress<T>` ze zdarzeniem `ProgressChanged`.
- **Punkt 3 (TaskAdvanced):** Kooperatywne anulowanie zadania za pomocą `CancellationToken`, timera `CancelAfter(100)` i obsługi `AggregateException` z filtrowaniem `ae.Flatten().Handle()`.
- **Punkt 4 (TaskAdvanced):** Warunkowe rozgałęzienia potoku kontynuacji — gałąź błędu `NotOnRanToCompletion` vs gałąź sukcesu `OnlyOnRanToCompletion` oczekiwane przez `Task.WaitAll`.
- **Punkt 5 (BenchmarkSum):** Tablica 10 000 000 elementów i sekwencyjny baseline sumowania (`foreach`).
- **Punkt 6 (BenchmarkSum):** Eksperymenty z sumowaniem równoległym: `Parallel.ForEach` bez blokady (wyścigi danych i błędna suma) vs z blokadą `lock` (wysoki narzut synchronizacji) vs LINQ `Sum()` vs PLINQ `ForAll()` vs PLINQ `AsParallel().Sum()`.
- **Punkt 7 (BenchmarkSum):** Równoległe sumowanie z partycjonowaniem zakresu na `Environment.ProcessorCount`, uruchomieniem zadań `Task.Run()` z akumulatorami lokalnymi i scalaniem `Task.WhenAll`.
- **Punkt 8 (BenchmarkSum):** Kompleksowy benchmark sumowania z nieliniową funkcją obciążeniową `calculatedValue(double)` wariantów sekwencyjnych, `Parallel.ForEach`, PLINQ oraz partycji TPL.

### [Sprawozdanie 10](./Sprawozdanie%2010/) — Klasa Parallel i Algorytmy Równoległe
- **Punkt 1:** Sterowanie pętlami równoległymi (`ParallelLoopState.Break` vs `ParallelLoopState.Stop`).
- **Punkt 2:** Bezblokadowa redukcja zmiennych lokalnych w `Parallel.For<TLocal>`.
- **Punkt 3:** Równoległe sortowanie przez scalanie (Parallel MergeSort z progiem sekwencyjnym).
- **Punkt 4:** Równoległe mnożenie macierzy (Parallel Matrix Multiplication).
- **Punkt 5:** Równoległe algorytmy metaheurystyczne (Algorytm Mrówkowy ACO dla problemu komiwojażera TSP).

---

## ☕ Część II — Java / JDK 21 (Sprawozdania 11–15)

### [Sprawozdanie 11](./Sprawozdanie%2011/) — Synchronizacja, Widoczność, Modyfikator `volatile` i Obiekty Niezmienne
- **Zadanie 1 (`zadanie1`):** Niezmienna klasa figury geometrycznej `ImmutableRectangle` (`final`, pola `private final`, `translate`, `stretch`, `rotate` o wielokrotność 90°) oraz wielowątkowy program testujący `TestImmutableRectangle`.
- **Zadanie 2a (`zadanie2a`):** Współdzielona zmienna `volatile long` (`VolatileLongDemo`) — weryfikacja braku rozrywania 64-bitowego (*word tearing*) oraz analiza utraty zapisów przy operacji złożonej.
- **Zadanie 2b (`zadanie2b`):** Synchronizacja dostępu do zmiennej `long` poprzez blok `synchronized (LOCK)` (`SynchronizedBlockLongDemo`).
- **Zadanie 2c (`zadanie2c`):** Dostęp do zmiennej `long` poprzez metody `synchronized` w klasie `SharedLongContainer` (`SynchronizedMethodLongDemo`).
- **Zadanie 2d (`zadanie2d`):** Koordynacja naprzemiennego odczytu i zapisu dwóch wątków za pomocą `wait()` i `notify()` klasy `Object` (`WaitNotifyLongDemo`).

### [Sprawozdanie 12](./Sprawozdanie%2012/) — Kolekcje Bezpieczne Wątkowo i Kolejki Blokujące
- **Zadanie 1a (`zadanie1a`):** Wielowątkowy `HashSet` z własną synchronizacją metod i bezpiecznym kopiowaniem `snapshot()` (`SynchronizedHashSetDemo`).
- **Zadanie 1b (`zadanie1b`):** Dekorator `Collections.synchronizedSet(new HashSet<>())` z jawną ręczną synchronizacją podczas iteracji (`CollectionsSynchronizedSetDemo`).
- **Zadanie 1c (`zadanie1c`):** Posortowany zbiór współbieżny `ConcurrentSkipListSet` ze słabo spójnymi iteratorami bez blokad (`ConcurrentSkipListSetDemo`).
- **Zadanie 1d (`zadanie1d`):** Zbiór kopiowany przy zapisie `CopyOnWriteArraySet` dla scenariuszy z przewagą odczytów (`CopyOnWriteArraySetDemo`).
- **Zadanie 2 (`zadanie2`):** Symulacja konserwatora budynku oraz wątków mieszkańców z użyciem `LinkedBlockingQueue` dla trzech zestawów parametrów obciążenia i pojemności bufora (`MaintenanceSimulationDemo`).

### [Sprawozdanie 13](./Sprawozdanie%2013/) — Synchronizatory Pakietu `java.util.concurrent`
- **Zadanie a (`zadanie_a`):** `CountDownLatch` — jednorazowe bramki startowe i synchronizacja gotowości modułów (`CountDownLatchDemo`).
- **Zadanie b (`zadanie_b`):** `CyclicBarrier` — wielofazowe obliczenia cykliczne z akcją bariery (`CyclicBarrierDemo`).
- **Zadanie c (`zadanie_c`):** `Phaser` — elastyczna bariera fazowa z dynamiczną rejestracją i wyrejestrowaniem uczestników (`PhaserDemo`).
- **Zadanie d (`zadanie_d`):** `Exchanger` — dwukierunkowa wymiana pełnego i pustego bufora danych w punktach spotkania (`ExchangerDemo`).
- **Zadanie e (`zadanie_e`):** `Semaphore` — sprawiedliwe zarządzanie pulą połączeń przez ograniczoną liczbę zezwoleń (`SemaphoreDemo`).
- **Zadanie f (`zadanie_f`):** `SynchronousQueue` — bezpośrednie przekazywanie zleceń jeden-do-jednego bez buforowania (`SynchronousQueueDemo`).

### [Sprawozdanie 14](./Sprawozdanie%2014/) — Anulowanie Zadań, `Lock`, `ReadWriteLock` i Zmienne Atomowe
- **Zadanie 1a (`zadanie1a`):** Kooperatywne anulowanie zadania za pomocą współdzielonej flagi `volatile` (`CancelByVolatileFlagDemo`).
- **Zadanie 1b (`zadanie1b`):** Anulowanie zadania przez przerwanie `Thread.interrupt()` i obsługę `InterruptedException` (`CancelByInterruptDemo`).
- **Zadanie 1c (`zadanie1c`):** Anulowanie asynchronicznego zadania `Callable` poprzez `Future.cancel(true)` (`CancelByFutureDemo`).
- **Zadanie 1d (`zadanie1d`):** Zatrzymanie usługi producent-konsument na `BlockingQueue` przy użyciu pigułki z trucizną (`CancelByPoisonPillDemo`).
- **Zadanie 2a (`zadanie2a`):** Bezblokadowy dostęp dwóch wątków czytających i jednego pisarza przy użyciu `AtomicInteger` (`AtomicAccessDemo`).
- **Zadanie 2b (`zadanie2b`):** Wyłączne blokowanie czytelników i pisarza za pomocą `ReentrantLock` (`LockAccessDemo`).
- **Zadanie 2c (`zadanie2c`):** Równoległy odczyt wielu wątków przy użyciu `ReentrantReadWriteLock` (`ReadWriteLockAccessDemo`).

### [Sprawozdanie 15](./Sprawozdanie%2015/) — Framework Fork/Join, Aktywny Obiekt oraz Wielowątkowe Serwery TCP
- **Zadanie 1a (`zadanie1a`):** Rekurencyjne zliczanie rozmiaru plików w katalogach i podkatalogach przy użyciu `ForkJoinPool` i `RecursiveTask<Long>` (`DirectorySizeForkJoinDemo`).
- **Zadanie 1b (`zadanie1b`):** Równoległe sortowanie przez scalanie (`MergeSortTask`) z progiem podziału `length > 2` w `ForkJoinPool` (`ForkJoinMergeSortDemo`).
- **Zadanie 2a (`zadanie2a_sync`, `zadanie2a_active`):** Symulacja windy współdzielonej przez wielu użytkowników w wariancie z metodami `synchronized` oraz jako **Aktywny Obiekt** z priorytetami w `PriorityBlockingQueue` (`SynchronizedElevatorDemo`, `ActiveObjectElevatorDemo`).
- **Zadanie 2b (`zadanie2b_sync`, `zadanie2b_active`):** Symulacja drukarki dla wielu użytkowników w wariancie `synchronized` oraz jako **Aktywny Obiekt** z obsługą priorytetów zadań (`SynchronizedPrinterDemo`, `ActiveObjectPrinterDemo`).
- **Zadanie 3a (`zadanie3a_bank`):** Klient i serwer TCP banku (`DEPOSIT`, `WITHDRAW`, `TRANSFER`, `BALANCE`) z porównaniem 5 strategii puli wątków (`BankComparisonDemo`).
- **Zadanie 3b (`zadanie3b_shop`):** Klient i serwer TCP sklepu (`LIST`, `BUY`) z ochroną stanów magazynowych i porównaniem 5 wariantów wielowątkowych (`ShopComparisonDemo`).
