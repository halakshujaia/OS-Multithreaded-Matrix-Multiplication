
public class Main {

    static final int[] SIZES = {100, 500, 1000};
    static final int[] THREAD_COUNTS = {2, 8, 16};
    static final int BLOCK_SIZE = 32;
    static final int RUNS = 5;

    public static void main(String[] args) throws InterruptedException {

        System.out.println("====================================");
        System.out.println("Matrix Multiplication Performance Test");
        System.out.println("Runs per experiment: " + RUNS);
        System.out.println("Block Size: " + BLOCK_SIZE);
        System.out.println("====================================");

        for (int n : SIZES) {

            System.out.println();
            System.out.println("====================================");
            System.out.println("Matrix Size: " + n + " x " + n);
            System.out.println("====================================");

            double[][] A = TiledMatrix.generateMatrix(n, 42);
            double[][] B = TiledMatrix.generateMatrix(n, 24);

            double[][] baselineResult = new double[n][n];

            double baselineAvg = measureBaseline(A, B, baselineResult, n, RUNS);

            System.out.printf("Baseline Single-threaded | Avg Time: %.6f seconds | Correct: Reference%n",
                    baselineAvg);

            for (int threads : THREAD_COUNTS) {

                System.out.println();
                System.out.println("------------------------------------");
                System.out.println("Threads: " + threads);
                System.out.println("------------------------------------");

                double[][] rowResult = new double[n][n];

                double rowAvg = measureRowWise(
                        A,
                        B,
                        rowResult,
                        n,
                        threads,
                        RUNS
                );

                boolean rowCorrect =
                        TiledMatrix.compareMatrices(baselineResult, rowResult, n);

                double rowSpeedup = baselineAvg / rowAvg;

                System.out.printf(
                        "Row-wise Parallelism | Avg Time: %.6f seconds | Speedup: %.2fx | Correct: %s%n",
                        rowAvg,
                        rowSpeedup,
                        rowCorrect ? "YES" : "NO"
                );

                double[][] columnResult = new double[n][n];

                double columnAvg = measureColumnWise(
                        A,
                        B,
                        columnResult,
                        n,
                        threads,
                        RUNS
                );

                boolean columnCorrect =
                        TiledMatrix.compareMatrices(
                                baselineResult,
                                columnResult,
                                n
                        );

                double columnSpeedup = baselineAvg / columnAvg;

                System.out.printf(
                        "Column-wise Parallelism | Avg Time: %.6f seconds | Speedup: %.2fx | Correct: %s%n",
                        columnAvg,
                        columnSpeedup,
                        columnCorrect ? "YES" : "NO"
                );

                double[][] tiledResult = new double[n][n];

                double tiledAvg =
                        TiledMatrix.measureTiledParallel(
                                A,
                                B,
                                tiledResult,
                                n,
                                threads,
                                BLOCK_SIZE,
                                RUNS
                        );

                boolean tiledCorrect =
                        TiledMatrix.compareMatrices(
                                baselineResult,
                                tiledResult,
                                n
                        );

                double tiledSpeedup = baselineAvg / tiledAvg;

                System.out.printf(
                        "Tiled Parallelism | Avg Time: %.6f seconds | Speedup: %.2fx | Correct: %s%n",
                        tiledAvg,
                        tiledSpeedup,
                        tiledCorrect ? "YES" : "NO"
                );
            }
        }

        System.out.println();
        System.out.println("====================================");
        System.out.println("All Tests Finished");
        System.out.println("====================================");
    }

    public static void multiplyBaseline(
            double[][] A,
            double[][] B,
            double[][] C,
            int n
    ) {

        TiledMatrix.zeroMatrix(C, n);

        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {

                double sum = 0.0;

                for (int k = 0; k < n; k++) {
                    sum += A[i][k] * B[k][j];
                }

                C[i][j] = sum;
            }
        }
    }

    public static double measureBaseline(
            double[][] A,
            double[][] B,
            double[][] result,
            int n,
            int runs
    ) {

        double totalTime = 0.0;

        for (int run = 1; run <= runs; run++) {

            long start = System.nanoTime();

            multiplyBaseline(A, B, result, n);

            long end = System.nanoTime();

            totalTime += (end - start) / 1_000_000_000.0;
        }

        return totalTime / runs;
    }

    public static double measureRowWise(
            double[][] A,
            double[][] B,
            double[][] result,
            int n,
            int numThreads,
            int runs
    ) throws InterruptedException {

        double totalTime = 0.0;

        for (int run = 1; run <= runs; run++) {

            TiledMatrix.zeroMatrix(result, n);

            long start = System.nanoTime();

            runRowWise(A, B, result, n, numThreads);

            long end = System.nanoTime();

            totalTime += (end - start) / 1_000_000_000.0;
        }

        return totalTime / runs;
    }

    public static void runRowWise(
            double[][] A,
            double[][] B,
            double[][] C,
            int n,
            int numThreads
    ) throws InterruptedException {

        RowWorker[] threads = new RowWorker[numThreads];

        int rowsPerThread = n / numThreads;

        for (int t = 0; t < numThreads; t++) {

            int startRow = t * rowsPerThread;

            int endRow =
                    (t == numThreads - 1)
                            ? n
                            : startRow + rowsPerThread;

            threads[t] = new RowWorker(
                    A,
                    B,
                    C,
                    startRow,
                    endRow,
                    n
            );

            threads[t].start();
        }

        for (int t = 0; t < numThreads; t++) {
            threads[t].join();
        }
    }

    public static double measureColumnWise(
            double[][] A,
            double[][] B,
            double[][] result,
            int n,
            int numThreads,
            int runs
    ) throws InterruptedException {

        double totalTime = 0.0;

        for (int run = 1; run <= runs; run++) {

            TiledMatrix.zeroMatrix(result, n);

            long start = System.nanoTime();

            runColumnWise(A, B, result, n, numThreads);

            long end = System.nanoTime();

            totalTime += (end - start) / 1_000_000_000.0;
        }

        return totalTime / runs;
    }

    public static void runColumnWise(
            double[][] A,
            double[][] B,
            double[][] C,
            int n,
            int numThreads
    ) throws InterruptedException {

        ColumnWorker[] threads = new ColumnWorker[numThreads];

        int colsPerThread = n / numThreads;

        for (int t = 0; t < numThreads; t++) {

            int startCol = t * colsPerThread;

            int endCol =
                    (t == numThreads - 1)
                            ? n
                            : startCol + colsPerThread;

            threads[t] = new ColumnWorker(
                    A,
                    B,
                    C,
                    startCol,
                    endCol,
                    n
            );

            threads[t].start();
        }

        for (int t = 0; t < numThreads; t++) {
            threads[t].join();
        }
    }
}