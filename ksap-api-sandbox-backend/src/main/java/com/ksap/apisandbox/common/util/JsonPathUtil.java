package com.ksap.apisandbox.common.util;

import com.jayway.jsonpath.JsonPath;

public final class JsonPathUtil {

    private JsonPathUtil() {}

    public static Object read(String json, String expression) {
        if (json == null || json.isBlank() || expression == null || expression.isBlank()) {
            return null;
        }
        try {
            return JsonPath.read(json, expression);
        } catch (Exception e) {
            return null;
        }
    }

    public static String readAsString(String json, String expression) {
        Object value = read(json, expression);
        return value == null ? null : String.valueOf(value);
    }
}
