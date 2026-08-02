
public class ColumnWorker extends Thread {

    private final double[][] A;
    private final double[][] B;
    private final double[][] C;

    private final int startCol;
    private final int endCol;

    private final int n;

    public ColumnWorker(
            double[][] A,
            double[][] B,
            double[][] C,
            int startCol,
            int endCol,
            int n
    ) {

        this.A = A;
        this.B = B;
        this.C = C;

        this.startCol = startCol;
        this.endCol = endCol;

        this.n = n;
    }

    @Override
    public void run() {

        for (int i = 0; i < n; i++) {

            for (int j = startCol; j < endCol; j++) {

                double sum = 0.0;

                for (int k = 0; k < n; k++) {

                    sum += A[i][k] * B[k][j];
                }

                C[i][j] = sum;
            }
        }
    }
}