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
package org.apache.commons.math4.legacy.fitting;

import java.util.Collection;

import org.apache.commons.math4.core.jdkmath.JdkMath;
import org.apache.commons.math4.legacy.analysis.polynomials.PolynomialFunction;

/**
 * Fits points to a {@link
 * org.apache.commons.math4.legacy.analysis.polynomials.PolynomialFunction.Parametric polynomial}
 * function.
 * <br>
 * The size of the {@link #withStartPoint(double[]) initial guess} array defines the
 * degree of the polynomial to be fitted.
 * They must be sorted in increasing order of the polynomial's degree.
 * The optimal values of the coefficients will be returned in the same order.
 *
 * @since 3.3
 */
public final class PolynomialCurveFitter extends SimpleCurveFitter {
    /** Parametric function to be fitted. */
    private static final PolynomialFunction.Parametric FUNCTION = new PolynomialFunction.Parametric();

    /**
     * Constructor used by the factory methods.
     *
     * @param guesser Method for providing an initial guess.
     * @param maxIter Maximum number of iterations of the optimization algorithm.
     */
    private PolynomialCurveFitter(ParameterGuesser guesser,
                                  int maxIter) {
        super(FUNCTION, null, guesser, maxIter);
    }

    /**
     * Creates a default curve fitter.
     * The initial guess is a constant polynomial with the largest absolute value
     * of the observations, and the maximum number of iterations of the
     * optimization algorithm is set to {@link Integer#MAX_VALUE}.
     *
     * @param degree Degree of the polynomial to be fitted.
     * @return a curve fitter.
     *
     * @see #withStartPoint(double[])
     * @see #withMaxIterations(int)
     */
    public static PolynomialCurveFitter create(int degree) {
        return new PolynomialCurveFitter(new ConstantGuesser(degree), Integer.MAX_VALUE);
    }

    /**
     * Guesses a constant polynomial of the same magnitude as the observations.
     * The first step of the optimizer is limited to a multiple of the norm of
     * the initial guess. With a guess of zero the limit would not depend on the
     * observations, and the optimizer could stop long before the solution.
     */
    private static final class ConstantGuesser extends ParameterGuesser {
        /** Degree of the polynomial. */
        private final int degree;

        /**
         * @param degree Degree of the polynomial to be fitted.
         */
        ConstantGuesser(int degree) {
            this.degree = degree;
        }

        /** {@inheritDoc} */
        @Override
        public double[] guess(Collection<WeightedObservedPoint> observations) {
            final double[] coefficients = new double[degree + 1];
            for (final WeightedObservedPoint p : observations) {
                // Observations without weight have no effect on the fit.
                if (p.getWeight() != 0) {
                    coefficients[0] = JdkMath.max(coefficients[0], JdkMath.abs(p.getY()));
                }
            }
            return coefficients;
        }
    }
}
