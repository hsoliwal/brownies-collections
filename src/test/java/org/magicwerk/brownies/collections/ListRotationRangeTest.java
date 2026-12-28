/*
 * Copyright 2026 Hitesh Soliwal and contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.magicwerk.brownies.collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

/** Tests the shared rotation contract, including generated primitive and boxed variants. */
@RunWith(Parameterized.class)
public class ListRotationRangeTest {
    private static final int[] DISTANCES = {0, 1, -1, 2, -2, 7, -7, Integer.MIN_VALUE, Integer.MAX_VALUE};

    @Parameterized.Parameters(name = "{0}")
    public static Collection<Object[]> families() {
        List<Object[]> rows = new ArrayList<>();
        for (String shape : Arrays.asList("GapList", "BigList")) {
            rows.add(new Object[] {shape, "", Object.class});
            String[] types = {"Boolean", "Byte", "Char", "Double", "Float", "Int", "Long", "Short"};
            Class<?>[] primitive = {boolean.class, byte.class, char.class, double.class,
                    float.class, int.class, long.class, short.class};
            for (int i = 0; i < types.length; i++) {
                rows.add(new Object[] {"primitive." + types[i] + shape, types[i], primitive[i]});
                rows.add(new Object[] {"primitive." + types[i] + "Obj" + shape, types[i], Object.class});
            }
        }
        return rows;
    }

    private final Class<?> listClass;
    private final String type;
    private final Method add;
    private final Method get;
    private final Method size;
    private final Method rotate;
    private final Method rotateRange;

    public ListRotationRangeTest(String name, String type, Class<?> addType) throws ReflectiveOperationException {
        this.listClass = Class.forName("org.magicwerk.brownies.collections." + name);
        this.type = type;
        this.add = listClass.getMethod("add", addType);
        this.get = listClass.getMethod("get", int.class);
        this.size = listClass.getMethod("size");
        this.rotate = listClass.getMethod("rotate", int.class);
        this.rotateRange = listClass.getMethod("rotate", int.class, int.class, int.class);
    }

    private static Object invoke(Method method, Object receiver, Object... arguments) throws Exception {
        try {
            return method.invoke(receiver, arguments);
        } catch (InvocationTargetException error) {
            Throwable cause = error.getCause();
            if (cause instanceof RuntimeException) {
                throw (RuntimeException) cause;
            }
            if (cause instanceof Error) {
                throw (Error) cause;
            }
            throw error;
        }
    }

    private Object newList(List<Object> values) throws Exception {
        Object list = listClass.getConstructor().newInstance();
        for (Object element : values) {
            invoke(add, list, element);
        }
        return list;
    }

    private List<Object> values() {
        List<Object> result = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            switch (type) {
            case "Boolean": result.add(i % 3 == 0); break;
            case "Byte": result.add((byte) (i - 3)); break;
            case "Char": result.add((char) ('a' + i)); break;
            case "Double": result.add(i == 0 ? -0.0d : i * 1.25d); break;
            case "Float": result.add(i == 0 ? -0.0f : i * 1.25f); break;
            case "Long": result.add((long) i); break;
            case "Short": result.add((short) (i - 3)); break;
            default: result.add(i); break;
            }
        }
        return result;
    }

    private List<Object> snapshot(Object list) throws Exception {
        int n = ((Integer) invoke(size, list)).intValue();
        List<Object> result = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            result.add(invoke(get, list, i));
        }
        return result;
    }

    @Test
    public void rotateEmptyAndZeroLengthRangeAreNoOps() throws Exception {
        for (int distance : DISTANCES) {
            List<Object> empty = Collections.emptyList();
            Object emptyList = newList(empty);
            invoke(rotate, emptyList, distance);
            assertEquals(empty, snapshot(emptyList));
            invoke(rotateRange, emptyList, 0, 0, distance);
            assertEquals(empty, snapshot(emptyList));

            List<Object> values = values();
            Object list = newList(values);
            for (int index = 0; index <= values.size(); index++) {
                invoke(rotateRange, list, index, 0, distance);
                assertEquals(values, snapshot(list));
            }
        }
    }

    @Test
    public void positiveRangesMatchJdkRotation() throws Exception {
        List<Object> original = values();
        for (int from = 0; from < original.size(); from++) {
            for (int len = 1; len <= original.size() - from; len++) {
                for (int distance : DISTANCES) {
                    List<Object> expected = new ArrayList<>(original);
                    Collections.rotate(expected.subList(from, from + len), distance);
                    Object actual = newList(original);
                    invoke(rotateRange, actual, from, len, distance);
                    assertEquals(expected, snapshot(actual));
                }
            }
        }
    }

    @Test
    public void overflowingRotationIndexIsRefused() throws Exception {
        assertOverflowRefused(rotateRange, Integer.MAX_VALUE, 1, 0);
    }

    @Test
    public void overflowingRotationLengthIsRefused() throws Exception {
        assertOverflowRefused(rotateRange, 1, Integer.MAX_VALUE, 0);
    }

    @Test
    public void overflowingReverseIndexIsRefused() throws Exception {
        assertOverflowRefused(listClass.getMethod("reverse", int.class, int.class), Integer.MAX_VALUE, 1);
    }

    private void assertOverflowRefused(Method operation, Object... args) throws Exception {
        List<Object> expected = values();
        Object list = newList(expected);
        try {
            invoke(operation, list, args);
            fail("Overflowing " + operation.getName() + " range accepted: " + Arrays.toString(args));
        } catch (IndexOutOfBoundsException expectedError) {
            assertEquals(expected, snapshot(list));
        }
    }

    @Test
    public void invalidRangeStillThrowsBeforeRotation() throws Exception {
        List<Object> expected = values();
        Object list = newList(expected);
        int[][] invalid = {{-1, 0}, {0, -1}, {expected.size() + 1, 0}, {expected.size(), 1}};
        for (int[] range : invalid) {
            try {
                invoke(rotateRange, list, range[0], range[1], 0);
                fail("Invalid range was accepted: " + Arrays.toString(range));
            } catch (IndexOutOfBoundsException expectedError) {
                assertEquals(expected, snapshot(list));
            }
        }
    }
}
