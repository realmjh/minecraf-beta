package com.minecraft.world;

import java.util.Random;

public class NoiseGenerator {

    private final int[] permutation;
    private final double[] gradients1D;
    private final double[][] gradients2D;
    private final double[][] gradients3D;

    public NoiseGenerator(long seed) {
        Random random = new Random(seed);
        permutation = new int[512];
        gradients1D = new double[512];
        gradients2D = new double[512][2];
        gradients3D = new double[512][3];

        // Generate permutation table
        int[] p = new int[256];
        for (int i = 0; i < 256; i++) {
            p[i] = i;
        }

        // Shuffle permutation
        for (int i = 255; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int temp = p[i];
            p[i] = p[j];
            p[j] = temp;
        }

        // Duplicate permutation table
        for (int i = 0; i < 256; i++) {
            permutation[i] = p[i];
            permutation[i + 256] = p[i];
        }

        // Generate gradients
        for (int i = 0; i < 512; i++) {
            gradients1D[i] = random.nextDouble() * 2 - 1;

            double angle = random.nextDouble() * Math.PI * 2;
            gradients2D[i][0] = Math.cos(angle);
            gradients2D[i][1] = Math.sin(angle);

            double theta = random.nextDouble() * Math.PI;
            double phi = random.nextDouble() * Math.PI * 2;
            gradients3D[i][0] = Math.sin(theta) * Math.cos(phi);
            gradients3D[i][1] = Math.sin(theta) * Math.sin(phi);
            gradients3D[i][2] = Math.cos(theta);
        }
    }

    public double noise(double x, double z) {
        int X = (int) Math.floor(x) & 255;
        int Z = (int) Math.floor(z) & 255;

        x -= Math.floor(x);
        z -= Math.floor(z);

        double u = fade(x);
        double v = fade(z);

        int aa = permutation[permutation[X] + Z];
        int ab = permutation[permutation[X] + Z + 1];
        int ba = permutation[permutation[X + 1] + Z];
        int bb = permutation[permutation[X + 1] + Z + 1];

        double x1 = lerp(u, grad2D(aa, x, z), grad2D(ba, x - 1, z));
        double x2 = lerp(u, grad2D(ab, x, z - 1), grad2D(bb, x - 1, z - 1));

        return lerp(v, x1, x2);
    }

    public double noise3D(double x, double y, double z) {
        int X = (int) Math.floor(x) & 255;
        int Y = (int) Math.floor(y) & 255;
        int Z = (int) Math.floor(z) & 255;

        x -= Math.floor(x);
        y -= Math.floor(y);
        z -= Math.floor(z);

        double u = fade(x);
        double v = fade(y);
        double w = fade(z);

        int aaa = permutation[permutation[permutation[X] + Y] + Z];
        int aba = permutation[permutation[permutation[X] + Y + 1] + Z];
        int aab = permutation[permutation[permutation[X] + Y] + Z + 1];
        int abb = permutation[permutation[permutation[X] + Y + 1] + Z + 1];
        int baa = permutation[permutation[permutation[X + 1] + Y] + Z];
        int bba = permutation[permutation[permutation[X + 1] + Y + 1] + Z];
        int bab = permutation[permutation[permutation[X + 1] + Y] + Z + 1];
        int bbb = permutation[permutation[permutation[X + 1] + Y + 1] + Z + 1];

        double x1 = lerp(u,
            grad3D(aaa, x, y, z),
            grad3D(baa, x - 1, y, z));
        double x2 = lerp(u,
            grad3D(aba, x, y - 1, z),
            grad3D(bba, x - 1, y - 1, z));
        double y1 = lerp(v, x1, x2);

        x1 = lerp(u,
            grad3D(aab, x, y, z - 1),
            grad3D(bab, x - 1, y, z - 1));
        x2 = lerp(u,
            grad3D(abb, x, y - 1, z - 1),
            grad3D(bbb, x - 1, y - 1, z - 1));
        double y2 = lerp(v, x1, x2);

        return lerp(w, y1, y2);
    }

    private double grad2D(int hash, double x, double z) {
        return gradients2D[hash & 511][0] * x + gradients2D[hash & 511][1] * z;
    }

    private double grad3D(int hash, double x, double y, double z) {
        int h = hash & 511;
        return gradients3D[h][0] * x + gradients3D[h][1] * y + gradients3D[h][2] * z;
    }

    private double fade(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    private double lerp(double t, double a, double b) {
        return a + t * (b - a);
    }

    // Fractal noise functions
    public double octaveNoise(double x, double z, int octaves, double persistence) {
        double total = 0;
        double frequency = 1;
        double amplitude = 1;
        double maxValue = 0;

        for (int i = 0; i < octaves; i++) {
            total += noise(x * frequency, z * frequency) * amplitude;
            maxValue += amplitude;
            amplitude *= persistence;
            frequency *= 2;
        }

        return total / maxValue;
    }

    public double octaveNoise3D(double x, double y, double z, int octaves, double persistence) {
        double total = 0;
        double frequency = 1;
        double amplitude = 1;
        double maxValue = 0;

        for (int i = 0; i < octaves; i++) {
            total += noise3D(x * frequency, y * frequency, z * frequency) * amplitude;
            maxValue += amplitude;
            amplitude *= persistence;
            frequency *= 2;
        }

        return total / maxValue;
    }
}