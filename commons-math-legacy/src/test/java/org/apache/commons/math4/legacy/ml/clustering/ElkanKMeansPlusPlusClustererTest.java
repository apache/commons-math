/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.apache.commons.math4.legacy.ml.clustering;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Assert;
import org.junit.Test;

import org.apache.commons.rng.simple.RandomSource;
import org.apache.commons.rng.sampling.shape.BoxSampler;
import org.apache.commons.math4.legacy.exception.ConvergenceException;
import org.apache.commons.math4.legacy.exception.NotStrictlyPositiveException;
import org.apache.commons.math4.legacy.exception.NumberIsTooSmallException;
import org.apache.commons.math4.legacy.ml.distance.EuclideanDistance;
import org.apache.commons.math4.legacy.stat.descriptive.moment.VectorialMean;
import org.apache.commons.math4.legacy.core.MathArrays;

/**
 * Tests for {@link ElkanKmeansPlusPlusClusterer}.
 */
public class ElkanKMeansPlusPlusClustererTest {
    @Test
    public void validateOneDimensionSingleClusterZeroMean() {
        final List<DoublePoint> testPoints = Arrays.asList(new DoublePoint(new double[]{1}),
                                                           new DoublePoint(new double[]{2}),
                                                           new DoublePoint(new double[]{-3}));
        final ElkanKMeansPlusPlusClusterer<DoublePoint> clusterer = new ElkanKMeansPlusPlusClusterer<>(1);
        final List<CentroidCluster<DoublePoint>> clusters = clusterer.cluster(testPoints);
        Assert.assertEquals(1, clusters.size());
        Assert.assertTrue(MathArrays.equals(new double[]{0}, clusters.get(0).getCenter().getPoint()));
    }

    @Test(expected = NumberIsTooSmallException.class)
    public void illegalKParameter() {
        final int n = 20;
        final int d = 3;
        final int k = 100;

        final List<DoublePoint> testPoints = generatePoints(n, d);
        final ElkanKMeansPlusPlusClusterer<DoublePoint> clusterer = new ElkanKMeansPlusPlusClusterer<>(k);
        clusterer.cluster(testPoints);
    }

    @Test
    public void numberOfClustersSameAsInputSize() {
        final int n = 3;
        final int d = 2;
        final int k = 3;

        final List<DoublePoint> testPoints = generatePoints(n, d);
        final ElkanKMeansPlusPlusClusterer<DoublePoint> clusterer = new ElkanKMeansPlusPlusClusterer<>(k);
        final List<CentroidCluster<DoublePoint>> clusters = clusterer.cluster(testPoints);
        Assert.assertEquals(k, clusters.size());
        Assert.assertEquals(1, clusters.get(0).getPoints().size());
        Assert.assertEquals(1, clusters.get(1).getPoints().size());
        Assert.assertEquals(1, clusters.get(2).getPoints().size());
    }

    @Test(expected = NullPointerException.class)
    public void illegalInputParameter() {
        final ElkanKMeansPlusPlusClusterer<DoublePoint> clusterer = new ElkanKMeansPlusPlusClusterer<>(10);
        clusterer.cluster(null);
    }

    @Test(expected = NumberIsTooSmallException.class)
    public void emptyInputPointsList() {
        final ElkanKMeansPlusPlusClusterer<DoublePoint> clusterer = new ElkanKMeansPlusPlusClusterer<>(10);
        clusterer.cluster(Collections.<DoublePoint>emptyList());
    }

    @Test(expected = NotStrictlyPositiveException.class)
    public void negativeKParameterValue() {
        new ElkanKMeansPlusPlusClusterer<>(-1);
    }

    @Test(expected = NotStrictlyPositiveException.class)
    public void kParameterEqualsZero() {
        new ElkanKMeansPlusPlusClusterer<>(0);
    }

    @Test
    public void oneClusterCenterShouldBeTheMean() {
        final int n = 100;
        final int d = 2;

        final List<DoublePoint> testPoints = generatePoints(n, d);
        final KMeansPlusPlusClusterer<DoublePoint> clusterer = new KMeansPlusPlusClusterer<>(1);

        final List<CentroidCluster<DoublePoint>> clusters = clusterer.cluster(testPoints);

        final VectorialMean mean = new VectorialMean(d);
        for (DoublePoint each : testPoints) {
            mean.increment(each.getPoint());
        }
        Assert.assertEquals(1, clusters.size());
        Assert.assertArrayEquals(mean.getResult(), clusters.get(0).getCenter().getPoint(), 1e-6);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testAllPointsIdentical() {
        final DoublePoint p = new DoublePoint(new double[] {0.0, 0.0});
        // Create 4 identical points.
        final List<DoublePoint> points = Arrays.asList(p, p, p, p);

        // Attempt to cluster into 2 clusters.
        ElkanKMeansPlusPlusClusterer<DoublePoint> clusterer =
            new ElkanKMeansPlusPlusClusterer<>(2);

        clusterer.cluster(points);
    }

    @Test
    public void testFewerDistinctPointsThanClusters() {
        final List<DoublePoint> points = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            points.add(new DoublePoint(new double[] {i % 3, 0}));
        }
        Assert.assertEquals(3, new ElkanKMeansPlusPlusClusterer<DoublePoint>(3).cluster(points).size());
        for (int i = 0; i < 20; i++) {
            final ElkanKMeansPlusPlusClusterer<DoublePoint> clusterer = new ElkanKMeansPlusPlusClusterer<>(4);
            Assert.assertThrows(IllegalArgumentException.class, () -> clusterer.cluster(points));
        }
    }

    /**
     * The seeding must work when one point is very far from the others.
     */
    @Test
    public void testOutlier() {
        final List<DoublePoint> points = generatePoints(50, 2);
        final DoublePoint outlier = new DoublePoint(new double[] {1e12, 1e12});
        points.add(outlier);
        for (int i = 0; i < 20; i++) {
            final List<CentroidCluster<DoublePoint>> clusters =
                new ElkanKMeansPlusPlusClusterer<DoublePoint>(4).cluster(points);
            Assert.assertEquals(4, clusters.size());
            int size = 0;
            for (final CentroidCluster<DoublePoint> c : clusters) {
                size += c.getPoints().size();
                if (c.getPoints().contains(outlier)) {
                    Assert.assertEquals(1, c.getPoints().size());
                }
            }
            Assert.assertEquals(points.size(), size);
        }
    }

    /**
     * With these points and seed a cluster loses all its points.
     */
    @Test
    public void testEmptyCluster() {
        final List<DoublePoint> points = Arrays.asList(new DoublePoint(new double[] {80, 18}),
                                                       new DoublePoint(new double[] {19, 29}),
                                                       new DoublePoint(new double[] {1, 7}),
                                                       new DoublePoint(new double[] {17, 10}),
                                                       new DoublePoint(new double[] {70, 13}));
        for (final KMeansPlusPlusClusterer.EmptyClusterStrategy strategy :
                 KMeansPlusPlusClusterer.EmptyClusterStrategy.values()) {
            final ElkanKMeansPlusPlusClusterer<DoublePoint> clusterer =
                new ElkanKMeansPlusPlusClusterer<>(3, 100, new EuclideanDistance(),
                                                   RandomSource.MT.create(1), strategy);
            if (strategy == KMeansPlusPlusClusterer.EmptyClusterStrategy.ERROR) {
                Assert.assertThrows(ConvergenceException.class, () -> clusterer.cluster(points));
            } else {
                int size = 0;
                for (final CentroidCluster<DoublePoint> c : clusterer.cluster(points)) {
                    Assert.assertFalse(c.getPoints().isEmpty());
                    size += c.getPoints().size();
                }
                Assert.assertEquals(points.size(), size);
            }
        }
    }

    /**
     * Generates a list of random uncorrelated points to cluster.
     *
     * @param n number of points
     * @param d dimensionality
     * @return list of n generated random vectors of dimension d.
     */
    private static List<DoublePoint> generatePoints(int n, int d) {
        final List<DoublePoint> results = new ArrayList<>();
        final double[] lower = new double[d];
        final double[] upper = new double[d];
        Arrays.fill(upper, 1);
        final BoxSampler rnd = BoxSampler.of(RandomSource.KISS.create(),
                                             lower,
                                             upper);

        for (int i = 0; i < n; i++) {
            results.add(new DoublePoint(rnd.sample()));
        }

        return results;
    }
}
