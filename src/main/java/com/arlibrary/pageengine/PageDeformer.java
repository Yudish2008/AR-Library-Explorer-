package com.arlibrary.pageengine;

/**
 * Pure-Java mathematical 3D paper deformation engine.
 * Deforms a {@link PageMesh} along arc-length-preserving cylindrical/conical curl curves
 * anchored at the book's center spine (u = 0) with corner-grab twist, lift, and elastic wave.
 */
public final class PageDeformer {

    /**
     * Deforms {@code mesh} into its current 3D curved paper pose without heap allocations.
     *
     * @param mesh            target subdivided page mesh
     * @param progress        turn progress in [0, 1] where 0 = resting right (+X), 1 = resting left (-X)
     * @param cornerBias      grabbed corner vertical bias in [-1, +1] (+1 top corner, -1 bottom corner)
     * @param liftAmount      extra vertical lift factor in [0, 1] during grabbing/lifting
     * @param curlIntensity   dynamic curl curvature multiplier (0 = almost flat, 1 = full curl)
     * @param elasticWave     damped settling bounce offset in [-1, 1]
     */
    public void deform(
            PageMesh mesh,
            double progress,
            double cornerBias,
            double liftAmount,
            double curlIntensity,
            double elasticWave
    ) {
        int cols = mesh.getCols();
        int rows = mesh.getRows();
        double width = mesh.getPageWidth();
        double height = mesh.getPageHeight();
        double ds = width / cols;

        float[] front = mesh.getFrontPointsBuffer();
        float[] back = mesh.getBackPointsBuffer();

        double clampedP = clamp(progress, 0.0, 1.0);
        double clampedBias = clamp(cornerBias, -1.0, 1.0);
        double clampedLift = clamp(liftAmount, 0.0, 1.0);
        double clampedCurl = clamp(curlIntensity, 0.0, 1.6);

        int stride = cols + 1;

        for (int r = 0; r <= rows; r++) {
            double v = (double) r / rows;
            double rowSigned = 0.5 - v; // +0.5 top (+Z), -0.5 bottom (-Z)
            double zBase = rowSigned * height;

            // Corner grab causes grabbed edge to lead slightly ahead of the opposite edge
            double cornerPhaseOffset = clampedBias * rowSigned * 0.24 * Math.sin(Math.PI * clampedP + 0.25);
            double localP = clamp(clampedP + cornerPhaseOffset, 0.0, 1.0);

            double smoothP = localP * localP * (3.0 - 2.0 * localP);
            double spineAngle = -Math.PI * smoothP; // 0 (right) -> -PI/2 (up) -> -PI (left)
            double midTurnSin = Math.sin(Math.PI * localP);

            // Outer edge curl loop: wraps around a dynamic curl radius mid-turn
            double curlAmplitude = (1.15 * midTurnSin * clampedCurl) + (0.35 * clampedLift * (1.0 - localP));

            double curX = 0.0;
            double curY = 0.0;

            for (int c = 0; c <= cols; c++) {
                double u = (double) c / cols;

                // Spine stiffness near u=0 smoothly gives way to curvature along the sheet
                double flexWeight = u * u * (1.6 - 0.6 * u);
                double curlAngle = curlAmplitude * flexWeight * 1.55;
                double settleBend = elasticWave * (u * u) * 0.28;

                // At rest on either side, preserve natural book gutter crown that arches up at spine and settles flat at fore-edge
                double gutterArch = -0.10 * Math.cos(u * Math.PI) * Math.cos(spineAngle) * (1.0 - midTurnSin);

                double grabLiftAngle = -clampedLift * Math.max(0.0, 0.5 + clampedBias * rowSigned) * u * 0.24;
                double tangentAngle = spineAngle + curlAngle + settleBend + gutterArch + grabLiftAngle;

                if (c > 0) {
                    curX += Math.cos(tangentAngle) * ds;
                    curY += Math.sin(tangentAngle) * ds;
                }

                // Subtle conical lift & corner curl along Z when grabbing top or bottom corner
                double coneShiftZ = -clampedBias * rowSigned * midTurnSin * u * 0.85;
                double z = zBase + coneShiftZ;
                double y = curY;

                // Surface normal in XY plane for separating reverse side by paper thickness
                double nx = -Math.sin(tangentAngle);
                double ny = Math.cos(tangentAngle);

                int idx = (r * stride + c) * 3;
                front[idx] = (float) curX;
                front[idx + 1] = (float) y;
                front[idx + 2] = (float) z;

                back[idx] = (float) (curX + nx * PageMesh.PAPER_THICKNESS);
                back[idx + 1] = (float) (y + ny * PageMesh.PAPER_THICKNESS);
                back[idx + 2] = (float) z;
            }
        }

        mesh.commitVertices();
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
