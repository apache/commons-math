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

package org.apache.commons.math4.legacy.analysis.solvers;

import org.apache.commons.math4.legacy.analysis.UnivariateFunction;
import org.apache.commons.math4.core.jdkmath.JdkMath;
import org.junit.Assert;
import org.junit.Test;

/**
 * Test case for {@link PegasusSolver Pegasus} solver.
 *
 */
public final class PegasusSolverTest extends BaseSecantSolverAbstractTest {
    /** {@inheritDoc} */
    @Override
    protected UnivariateSolver getSolver() {
        return new PegasusSolver();
    }

    /** {@inheritDoc} */
    @Override
    protected int[] getQuinticEvalCounts() {
        return new int[] {3, 7, 9, 8, 9, 8, 10, 10, 12, 16, 18};
    }

    @Test
    public void testSmallFunctionValues() {
        // exp(-x) - 1e-200 changes sign at 200 * ln(10), but the product of the
        // two bracket values underflows to zero.
        final UnivariateFunction f = x -> JdkMath.exp(-x) - 1e-200;
        final PegasusSolver solver = new PegasusSolver(1e-14, 1e-9, 1e-250);
        Assert.assertEquals(200 * JdkMath.log(10), solver.solve(200, f, 400, 500), 1e-8);
    }
}
