package com.arlibrary.utils;

import com.arlibrary.scene.LibraryEnvironment;

import java.util.List;

/**
 * Resolves 2D floor-plane circle-vs-AABB collisions against room walls
 * and library furniture obstacles with smooth axis sliding.
 */
public final class CollisionDetector {

    private final double minX;
    private final double maxX;
    private final double minZ;
    private final double maxZ;
    private final List<LibraryEnvironment.ObstacleBounds> obstacles;

    public CollisionDetector(
            double minX,
            double maxX,
            double minZ,
            double maxZ,
            List<LibraryEnvironment.ObstacleBounds> obstacles
    ) {
        this.minX = minX;
        this.maxX = maxX;
        this.minZ = minZ;
        this.maxZ = maxZ;
        this.obstacles = List.copyOf(obstacles);
    }

    public boolean isBlocked(double x, double z, double radius) {
        if (x - radius < minX || x + radius > maxX || z - radius < minZ || z + radius > maxZ) {
            return true;
        }
        for (LibraryEnvironment.ObstacleBounds obstacle : obstacles) {
            if (obstacle.contains(x, z, radius)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Attempts to move from (currentX, currentZ) to (targetX, targetZ),
     * sliding independently along X or Z if a diagonal move hits a wall or furniture.
     */
    public double[] resolveMovement(double currentX, double currentZ, double targetX, double targetZ, double radius) {
        if (!isBlocked(targetX, targetZ, radius)) {
            return new double[]{targetX, targetZ};
        }

        double resolvedX = currentX;
        double resolvedZ = currentZ;

        if (!isBlocked(targetX, currentZ, radius)) {
            resolvedX = targetX;
        }
        if (!isBlocked(resolvedX, targetZ, radius)) {
            resolvedZ = targetZ;
        }
        return new double[]{resolvedX, resolvedZ};
    }
}
