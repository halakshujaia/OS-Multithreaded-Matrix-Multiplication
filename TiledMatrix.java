
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class TiledMatrix {

    static final double EPSILON = 1e-6;

    public static double[][] generateMatrix(int n, int seed) {

        Random random = new Random(seed);

        double[][] matrix = new double[n][n];

        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {

                matrix[i][j] = random.nextDouble();
            }
        }

        return matrix;
    }

    public static double measureTiledParallel(
            double[][] A,
            double[][] B,
            double[][] result,
            int n,
            int numThreads,
            int blockSize,
            int runs
    ) throws InterruptedException {

        double totalTime = 0.0;

        for (int run = 1; run <= runs; run++) {

            long start = System.nanoTime();

            tiledParallelMultiply(
                    A,
                    B,
                    result,
                    n,
                    numThreads,
                    blockSize
            );

            long end = System.nanoTime();

            totalTime += (end - start) / 1_000_000_000.0;
        }

        return totalTime / runs;
    }

    public static void tiledParallelMultiply(
            double[][] A,
            double[][] B,
            double[][] C,
            int n,
            int numThreads,
            int blockSize
    ) throws InterruptedException {

        zeroMatrix(C, n);

        int numBlocks =
                (n + blockSize - 1) / blockSize;

        int totalBlocks =
                numBlocks * numBlocks;

        ExecutorService executor =
                Executors.newFixedThreadPool(numThreads);

        for (int threadId = 0; threadId < numThreads; threadId++) {

            final int id = threadId;

            executor.execute(() -> {

                for (
                        int blockId = id;
                        blockId < totalBlocks;
                        blockId += numThreads
                ) {

                    int blockRow =
                            blockId / numBlocks;

                    int blockCol =
                            blockId % numBlocks;

                    int rowStart =
                            blockRow * blockSize;

                    int colStart =
                            blockCol * blockSize;

                    int rowEnd =
                            Math.min(rowStart + blockSize, n);

                    int colEnd =
                            Math.min(colStart + blockSize, n);

                    computeTile(
                            A,
                            B,
                            C,
                            n,
                            rowStart,
                            rowEnd,
                            colStart,
                            colEnd,
                            blockSize
                    );
                }
            });
        }

        executor.shutdown();

        executor.awaitTermination(
                1,
                TimeUnit.HOURS
        );
    }

    private static void computeTile(
            double[][] A,
            double[][] B,
            double[][] C,
            int n,
            int rowStart,
            int rowEnd,
            int colStart,
            int colEnd,
            int blockSize
    ) {

        for (int kk = 0; kk < n; kk += blockSize) {

            int kEnd =
                    Math.min(kk + blockSize, n);

            for (int i = rowStart; i < rowEnd; i++) {

                for (int j = colStart; j < colEnd; j++) {

                    double sum = C[i][j];

                    for (int k = kk; k < kEnd; k++) {

                        sum += A[i][k] * B[k][j];
                    }

                    C[i][j] = sum;
                }
            }
        }
    }

    public static void zeroMatrix(
            double[][] matrix,
            int n
    ) {

        for (int i = 0; i < n; i++) {

            for (int j = 0; j < n; j++) {

                matrix[i][j] = 0.0;
            }
        }
    }

    public static boolean compareMatrices(
            double[][] A,
            double[][] B,
            int n
    ) {

        for (int i = 0; i < n; i++) {

            for (int j = 0; j < n; j++) {

                if (Math.abs(A[i][j] - B[i][j]) > EPSILON) {

                    return false;
                }
            }
        }

        return true;
    }
}