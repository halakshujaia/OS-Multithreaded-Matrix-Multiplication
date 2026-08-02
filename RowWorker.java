
public class RowWorker extends Thread {

    private final double[][] A;
    private final double[][] B;
    private final double[][] C;

    private final int startRow;
    private final int endRow;

    private final int n;

    public RowWorker(
            double[][] A,
            double[][] B,
            double[][] C,
            int startRow,
            int endRow,
            int n
    ) {

        this.A = A;
        this.B = B;
        this.C = C;

        this.startRow = startRow;
        this.endRow = endRow;

        this.n = n;
    }

    @Override
    public void run() {

        for (int i = startRow; i < endRow; i++) {

            for (int j = 0; j < n; j++) {

                double sum = 0.0;

                for (int k = 0; k < n; k++) {

                    sum += A[i][k] * B[k][j];
                }

                C[i][j] = sum;
            }
        }
    }
}