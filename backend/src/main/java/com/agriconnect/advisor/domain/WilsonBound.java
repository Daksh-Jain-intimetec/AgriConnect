package com.agriconnect.advisor.domain;

/**
 * The Wilson score lower bound of a success rate (section 10.2). It stops two good results from looking as
 * convincing as two hundred: the fewer the samples, the further the bound sits below the observed rate.
 */
public final class WilsonBound {

    /** 95 percent confidence. */
    public static final double Z = 1.96;

    private WilsonBound() {
    }

    /** Returns 0 when there are no samples. StrictMath keeps results identical on every platform. */
    public static double lowerBound(int successes, int samples) {
        if (samples <= 0) {
            return 0.0;
        }
        if (successes < 0 || successes > samples) {
            throw new IllegalArgumentException("successes must be between 0 and samples");
        }
        double n = samples;
        double p = successes / n;
        double z2 = Z * Z;
        double centre = p + z2 / (2 * n);
        double margin = Z * StrictMath.sqrt(p * (1 - p) / n + z2 / (4 * n * n));
        return Math.max(0.0, (centre - margin) / (1 + z2 / n));
    }
}
