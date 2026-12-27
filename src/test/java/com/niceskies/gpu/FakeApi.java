package com.niceskies.gpu;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Minimal stand-ins for RuneLite API interfaces, so tests can run without the game client.
 * Any method that was not given an answer returns {@code 0}, {@code false} or {@code null}.
 *
 * Test code only: {@link Proxy} must never be used in {@code src/main} (Plugin Hub forbids reflection).
 */
final class FakeApi
{
    private final Map<String, Function<Object[], Object>> answers = new HashMap<>();

    static FakeApi of()
    {
        return new FakeApi();
    }

    FakeApi with(String method, Object value)
    {
        answers.put(method, args -> value);
        return this;
    }

    FakeApi answer(String method, Function<Object[], Object> fn)
    {
        answers.put(method, fn);
        return this;
    }

    <T> T as(Class<T> type)
    {
        Object proxy = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (self, method, args) ->
        {
            Function<Object[], Object> fn = answers.get(method.getName());
            if (fn != null)
            {
                return fn.apply(args);
            }
            switch (method.getName())
            {
                case "hashCode":
                    return System.identityHashCode(self);
                case "equals":
                    return self == args[0];
                case "toString":
                    return "fake " + type.getSimpleName();
                default:
                    return defaultValue(method.getReturnType());
            }
        });
        return type.cast(proxy);
    }

    private static Object defaultValue(Class<?> r)
    {
        if (r == boolean.class) return false;
        if (r == int.class) return 0;
        if (r == long.class) return 0L;
        if (r == float.class) return 0.0f;
        if (r == double.class) return 0.0;
        if (r == short.class) return (short) 0;
        if (r == byte.class) return (byte) 0;
        if (r == char.class) return (char) 0;
        return null;
    }
}
