import java.util.Scanner;

public class mullmatrix {
    public static void onMult (int m_ar, int m_br) {
        double Time1, Time2;

        double temp;
        int i, j, k;

        double[] pha = new double[m_ar * m_br];
        double[] phb = new double[m_ar * m_br];
        double[] phc = new double[m_ar * m_br];

        for (i = 0; i < m_ar; i++) {
            for (j = 0; j < m_br; j++) {
                pha[i * m_ar + j] = (double) 1.0;
                phb[i * m_ar + j] = (double) (i + 1);
                phc[i * m_ar + j] = (double) 0.0;
            }
        }

        Time1 = System.currentTimeMillis();

        for (i = 0; i < m_ar; i++) {
            for (j = 0; j < m_br; j++) {
                temp = 0.0;
                for (k = 0; k < m_ar; k++) {
                    temp += pha[i * m_ar + k] * phb[k * m_ar + j];
                }
                phc[i * m_ar + j] = temp;
            }
        }

        Time2 = System.currentTimeMillis();
        System.out.println("Time: " + ((Time2 - Time1) / 1000) + " seconds");
        System.out.println("Result matrix: ");
        for (i = 0; i < Math.min(10, m_ar); i++) {
            System.out.printf("%3.3f", phc[i]);
        }
    }

    public static void onMultLine (int m_ar, int m_br) {
        double Time1, Time2;

        int i, j, q;

        double[] pha = new double[m_ar * m_br];
        double[] phb = new double[m_ar * m_br];
        double[] phc = new double[m_ar * m_br];

        for (i = 0; i < m_ar; i++) {
            for (j = 0; j < m_br; j++) {
                pha[i * m_ar + j] = (double) 1.0;
                phb[i * m_ar + j] = (double) (i + 1);
                phc[i * m_ar + j] = (double) 0.0;
            }
        }

        Time1 = System.currentTimeMillis();

        for (i = 0; i < m_ar; i++) {
            for (j = 0; j < m_br; j++) {
                for (q = 0; q < m_ar; q++) {
                    phc[i * m_ar + q] += pha[i * m_ar + j] * phb[j * m_ar + q];
                }
            }
        }

        Time2 = System.currentTimeMillis();
        System.out.println("Time: " + ((Time2 - Time1) / 1000) + " seconds");
        System.out.println("Result matrix: ");
        for (i = 0; i < Math.min(10, m_ar); i++) {
            System.out.printf("%3.3f", phc[i]);
        }
    }

    public static void onMultBlock(int m_ar, int m_br, int bkSize) {
        double Time1, Time2;

        int i, j, q, ii, jj, qq;

        double[] pha = new double[m_ar * m_br];
        double[] phb = new double[m_ar * m_br];
        double[] phc = new double[m_ar * m_br];

        for (i = 0; i < m_ar; i++) {
            for (j = 0; j < m_br; j++) {
                pha[i * m_ar + j] = (double) 1.0;
                phb[i * m_ar + j] = (double) (i + 1);
                phc[i * m_ar + j] = (double) 0.0;
            }
        }

        Time1 = System.currentTimeMillis();

        for (i = 0; i < m_ar; i += bkSize) {
            for (j = 0; j < m_br; j += bkSize) {
                for (q = 0; q < m_ar; q += bkSize) {
                    for (ii = i; ii < i + bkSize; ii++)
                    {
                        for (jj = j; jj < j + bkSize; jj++)
                        {
                            for (qq = q; qq < q + bkSize; qq++)
                            {
                                phc[ii * m_ar + qq] += pha[ii * m_ar + jj] * phb[jj * m_ar + qq];
                            }
                        }
                    }
                }
            }
        }

        Time2 = System.currentTimeMillis();
        System.out.println("Time: " + ((Time2 - Time1) / 1000) + " seconds");
        System.out.println("Result matrix: ");
        for (i = 0; i < Math.min(10, m_ar); i++) {
            System.out.printf("%3.3f", phc[i]);
        }
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int lin, col, bkSize, op;
        while (true)
        {
            System.out.printf("1. Multiplication\n2. Line Multiplication\n3. Block Multiplication\nSelection?: ");
            op = sc.nextInt();
            if (op == 0) {
                break;
            }
            System.out.printf("Dimensions: lins=cols  ? ");
            lin = sc.nextInt();
            col = lin;
            switch (op) {
                case 1:
                    onMult(lin, col);
                    break;
                case 2:
                    onMultLine(lin, col);
                    break;
                case 3:
                    System.out.printf("Block size?: ");
                    bkSize = sc.nextInt();
                    onMultBlock(lin, col, bkSize);
                    break;
                default:
                    break;
            }
        }
        sc.close();
    }
}