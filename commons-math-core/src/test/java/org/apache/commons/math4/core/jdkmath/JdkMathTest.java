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
package org.apache.commons.math4.core.jdkmath;

import java.util.List;
import java.util.ArrayList;
import java.util.Arrays;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;

import org.junit.Test;
import org.junit.Assert;

/**
 * Tests for {@link JdkMath}.
 */
public class JdkMathTest {
    /** Separator. */
    private static final String LINE_SEP = System.lineSeparator();

    /**
     * Drop-in replacement of {@link Math} with {@link JdkMath} is only valid
     * for Java 8.
     * Test should be updated when {@code AccurateMath} implements functions
     * added in Java 9+.
     */
    @Test
    public void checkMissingMethods() {
        final String runtimeVersion = System.getProperty("java.runtime.version");
        final boolean doTest = runtimeVersion.matches("^1\\.8\\..*");
        org.junit.Assume.assumeTrue(doTest);

        final List<String> notFound = compareClassMethods(StrictMath.class,
                                                          JdkMath.class);
        if (!notFound.isEmpty()) {
            final StringBuilder sb = new StringBuilder();
            sb.append("JdkMath is missing the following StrictMath methods:");
            for (String m : notFound) {
                sb.append(LINE_SEP).append(m);
            }
            Assert.fail(sb.toString());
        }
    }

    /**
     * @param class1 Reference implementation.
     * @param class2 Alternate implementation.
     * @return the methods defined in {@code class1} that are not in {@code class2}.
     */
    private List<String> compareClassMethods(Class<?> class1,
                                             Class<?> class2) {
        final List<String> notFound = new ArrayList<>();
        for (Method method1 : class1.getDeclaredMethods()) {
            if (Modifier.isPublic(method1.getModifiers())) {
                final Type[] params = method1.getGenericParameterTypes();
                try {
                    class2.getDeclaredMethod(method1.getName(), (Class[]) params);
                } catch (NoSuchMethodException e) {
                    notFound.add(method1.toString());
                }
            }
        }

        return notFound;
    }

    /**
     * Check each method of {@link JdkMath} returns the result of the implementation selected by the
     * system property {@code org.apache.commons.math.jdkmath} (default {@code CM}). Each method is called
     * with arguments including special values and the results (or exception classes) must be identical.
     *
     * <p>The selection is made once when the class is initialized. The other implementations are
     * tested by running the test in a JVM with the property set (see the surefire executions in the
     * module POM).
     *
     * <p>This verifies the function used by each method. It cannot distinguish {@link Math} from
     * {@link StrictMath} for functions where the platform gives the same results for both.
     */
    @Test
    public void checkImplementation() throws ReflectiveOperationException {
        final String prop = System.getProperty("org.apache.commons.math.jdkmath");
        final JdkMath.Impl impl = prop == null ? JdkMath.Impl.CM : JdkMath.Impl.valueOf(prop);
        final Class<?> expected;
        switch (impl) {
        case JDK:
            expected = Math.class;
            break;
        case SM:
            expected = StrictMath.class;
            break;
        default:
            expected = AccurateMath.class;
            break;
        }
        Assert.assertEquals("PI", getConstant(expected, "PI"), JdkMath.PI, 0);
        Assert.assertEquals("E", getConstant(expected, "E"), JdkMath.E, 0);

        int count = 0;
        for (Method method : JdkMath.class.getDeclaredMethods()) {
            if (!Modifier.isPublic(method.getModifiers()) ||
                !Modifier.isStatic(method.getModifiers()) ||
                "random".equals(method.getName())) {
                continue;
            }
            final String name = method.getName();
            // Functions not in the JDK of the minimum version use AccurateMath
            final Class<?> target;
            if ("asinh".equals(name) || "acosh".equals(name) || "atanh".equals(name)) {
                target = AccurateMath.class;
            } else if (expected == StrictMath.class && name.matches("(increment|decrement|negate)Exact")) {
                // Not in StrictMath (Java 8)
                target = Math.class;
            } else if (expected == AccurateMath.class && ("sqrt".equals(name) || "negateExact".equals(name))) {
                // Not in AccurateMath
                target = Math.class;
            } else {
                target = expected;
            }
            final Method ref = target.getMethod(name, method.getParameterTypes());
            for (Object[] args : arguments(method.getParameterTypes())) {
                final Object r1 = invoke(method, args);
                final Object r2 = invoke(ref, args);
                if (!r2.equals(r1)) {
                    Assert.fail(impl + " " + name + Arrays.toString(args) + ": expected " + r2 + ", actual " + r1);
                }
                count++;
            }
        }
        Assert.assertTrue("No calls", count > 0);
    }

    private static double getConstant(Class<?> c, String name) throws ReflectiveOperationException {
        return c.getField(name).getDouble(null);
    }

    /**
     * Invoke the method.
     *
     * @param m Method.
     * @param args Arguments.
     * @return the result, or the class of the exception thrown
     */
    private static Object invoke(Method m, Object[] args) throws IllegalAccessException {
        try {
            return m.invoke(null, args);
        } catch (InvocationTargetException e) {
            return e.getCause().getClass();
        }
    }

    /**
     * Create arguments for the parameter types: the combinations of values for each type.
     *
     * @param types Parameter types.
     * @return the arguments
     */
    private static List<Object[]> arguments(Class<?>[] types) {
        List<Object[]> list = new ArrayList<>();
        list.add(new Object[0]);
        for (Class<?> type : types) {
            final Object[] values = values(type, types.length);
            final List<Object[]> next = new ArrayList<>();
            for (Object[] a : list) {
                for (Object v : values) {
                    final Object[] b = Arrays.copyOf(a, a.length + 1);
                    b[a.length] = v;
                    next.add(b);
                }
            }
            list = next;
        }
        return list;
    }

    /**
     * Values for a parameter type. Fewer values are used for methods with several parameters.
     *
     * @param type Parameter type.
     * @param n Number of parameters.
     * @return the values
     */
    private static Object[] values(Class<?> type, int n) {
        if (type == double.class) {
            final double[] v = n == 1 ?
                new double[] {0.0, -0.0, 1, -1, 0.5, -0.75, 1.5, 2.5, -3.7, 0.1, 10, 100.25, 1e-10, 1e10,
                    1e-300, -1e300, Math.PI / 3, 709.5, -745.5, Double.MIN_VALUE, Double.MIN_NORMAL,
                    Double.MAX_VALUE, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NaN} :
                new double[] {0.0, -0.0, 1, -1, 0.5, 2.5, -3.7, 1e-300, 1e300, Double.POSITIVE_INFINITY,
                    Double.NaN};
            return Arrays.stream(v).boxed().toArray();
        }
        if (type == float.class) {
            final float[] v = {0.0f, -0.0f, 1, -1, 0.5f, 2.5f, -3.7f, 1e-30f, 1e30f, Float.MIN_VALUE,
                Float.MAX_VALUE, Float.POSITIVE_INFINITY, Float.NaN};
            final Object[] o = new Object[v.length];
            for (int i = 0; i < v.length; i++) {
                o[i] = v[i];
            }
            return o;
        }
        if (type == int.class) {
            return new Object[] {0, 1, -1, 7, -13, 1 << 20, Integer.MAX_VALUE, Integer.MIN_VALUE};
        }
        if (type == long.class) {
            return new Object[] {0L, 1L, -1L, 7L, -13L, 1L << 40, Long.MAX_VALUE, Long.MIN_VALUE};
        }
        throw new IllegalStateException("Unsupported parameter type: " + type);
    }
}
