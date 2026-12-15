package com.vector.json;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A deliberately small, strict JSON reader and writer for Vector's API and
 * prototype storage. It is not a general-purpose JSON library.
 *
 * <p>Reading follows RFC 8259 strictly: no comments, no trailing commas, no
 * single quotes, no leading zeros, no NaN or Infinity, no raw control
 * characters in strings, no unpaired surrogates, no duplicate object keys, and
 * nothing after the top-level value. Nesting is limited to {@value #MAX_DEPTH}
 * levels.
 *
 * <p>Values map to Java types as follows: object to {@code LinkedHashMap<String,
 * Object>}, array to {@code ArrayList<Object>}, string to {@code String},
 * integer to {@code Long} (or {@code BigDecimal} if it does not fit), other
 * numbers to {@code Double}, {@code true}/{@code false} to {@code Boolean}, and
 * {@code null} to Java {@code null}.
 */
public final class Json {
    public static final int MAX_DEPTH = 64;

    private Json() {
    }

    // ------------------------------------------------------------------ read

    public static Object parse(String text) {
        if (text == null) {
            throw new JsonException("No JSON text");
        }
        Parser p = new Parser(text);
        p.skipWhitespace();
        if (p.atEnd()) {
            throw new JsonException("Empty JSON text");
        }
        Object v = p.readValue(0);
        p.skipWhitespace();
        if (!p.atEnd()) {
            throw p.error("Unexpected content after the JSON value");
        }
        return v;
    }

    /** Parses text that must be a JSON object. */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> parseObject(String text) {
        Object v = parse(text);
        if (!(v instanceof Map)) {
            throw new JsonException("Expected a JSON object");
        }
        return (Map<String, Object>) v;
    }

    private static final class Parser {
        private final String s;
        private int i;

        Parser(String s) {
            this.s = s;
        }

        boolean atEnd() {
            return i >= s.length();
        }

        JsonException error(String message) {
            return new JsonException(message + " at position " + i);
        }

        void skipWhitespace() {
            while (i < s.length()) {
                char c = s.charAt(i);
                if (c == ' ' || c == '\t' || c == '\n' || c == '\r') {
                    i++;
                } else {
                    break;
                }
            }
        }

        Object readValue(int depth) {
            if (depth > MAX_DEPTH) {
                throw error("JSON is nested too deeply");
            }
            if (atEnd()) {
                throw error("Unexpected end of JSON");
            }
            char c = s.charAt(i);
            return switch (c) {
                case '{' -> readObject(depth);
                case '[' -> readArray(depth);
                case '"' -> readString();
                case 't' -> literal("true", Boolean.TRUE);
                case 'f' -> literal("false", Boolean.FALSE);
                case 'n' -> literal("null", null);
                default -> {
                    if (c == '-' || (c >= '0' && c <= '9')) {
                        yield readNumber();
                    }
                    throw error("Unexpected character '" + printable(c) + "'");
                }
            };
        }

        private Object literal(String word, Object value) {
            if (!s.startsWith(word, i)) {
                throw error("Invalid literal");
            }
            i += word.length();
            return value;
        }

        private Map<String, Object> readObject(int depth) {
            Map<String, Object> map = new LinkedHashMap<>();
            i++; // {
            skipWhitespace();
            if (!atEnd() && s.charAt(i) == '}') {
                i++;
                return map;
            }
            while (true) {
                skipWhitespace();
                if (atEnd() || s.charAt(i) != '"') {
                    throw error("Expected a string key");
                }
                String key = readString();
                if (map.containsKey(key)) {
                    throw error("Duplicate key \"" + key + "\"");
                }
                skipWhitespace();
                if (atEnd() || s.charAt(i) != ':') {
                    throw error("Expected ':' after key");
                }
                i++;
                skipWhitespace();
                map.put(key, readValue(depth + 1));
                skipWhitespace();
                if (atEnd()) {
                    throw error("Unterminated object");
                }
                char c = s.charAt(i++);
                if (c == '}') {
                    return map;
                }
                if (c != ',') {
                    throw error("Expected ',' or '}' in object");
                }
            }
        }

        private List<Object> readArray(int depth) {
            List<Object> list = new ArrayList<>();
            i++; // [
            skipWhitespace();
            if (!atEnd() && s.charAt(i) == ']') {
                i++;
                return list;
            }
            while (true) {
                skipWhitespace();
                list.add(readValue(depth + 1));
                skipWhitespace();
                if (atEnd()) {
                    throw error("Unterminated array");
                }
                char c = s.charAt(i++);
                if (c == ']') {
                    return list;
                }
                if (c != ',') {
                    throw error("Expected ',' or ']' in array");
                }
            }
        }

        private String readString() {
            i++; // opening quote
            StringBuilder sb = new StringBuilder();
            while (true) {
                if (atEnd()) {
                    throw error("Unterminated string");
                }
                char c = s.charAt(i++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c < 0x20) {
                    throw error("Control character in string must be escaped");
                }
                if (c == '\\') {
                    if (atEnd()) {
                        throw error("Unterminated escape");
                    }
                    char e = s.charAt(i++);
                    switch (e) {
                        case '"' -> sb.append('"');
                        case '\\' -> sb.append('\\');
                        case '/' -> sb.append('/');
                        case 'b' -> sb.append('\b');
                        case 'f' -> sb.append('\f');
                        case 'n' -> sb.append('\n');
                        case 'r' -> sb.append('\r');
                        case 't' -> sb.append('\t');
                        case 'u' -> {
                            char u = readHex4();
                            if (Character.isHighSurrogate(u)) {
                                if (i + 6 <= s.length() && s.charAt(i) == '\\' && s.charAt(i + 1) == 'u') {
                                    i += 2;
                                    char low = readHex4();
                                    if (!Character.isLowSurrogate(low)) {
                                        throw error("Unpaired surrogate in \\u escape");
                                    }
                                    sb.append(u).append(low);
                                } else {
                                    throw error("Unpaired surrogate in \\u escape");
                                }
                            } else if (Character.isLowSurrogate(u)) {
                                throw error("Unpaired surrogate in \\u escape");
                            } else {
                                sb.append(u);
                            }
                        }
                        default -> throw error("Invalid escape '\\" + printable(e) + "'");
                    }
                } else if (Character.isHighSurrogate(c)) {
                    if (atEnd() || !Character.isLowSurrogate(s.charAt(i))) {
                        throw error("Unpaired surrogate in string");
                    }
                    sb.append(c).append(s.charAt(i++));
                } else if (Character.isLowSurrogate(c)) {
                    throw error("Unpaired surrogate in string");
                } else {
                    sb.append(c);
                }
            }
        }

        private char readHex4() {
            if (i + 4 > s.length()) {
                throw error("Incomplete \\u escape");
            }
            int v = 0;
            for (int k = 0; k < 4; k++) {
                int d = Character.digit(s.charAt(i++), 16);
                if (d < 0) {
                    throw error("Invalid hex digit in \\u escape");
                }
                v = v * 16 + d;
            }
            return (char) v;
        }

        private Object readNumber() {
            int start = i;
            if (s.charAt(i) == '-') {
                i++;
            }
            if (atEnd()) {
                throw error("Incomplete number");
            }
            if (s.charAt(i) == '0') {
                i++;
                if (!atEnd() && Character.isDigit(s.charAt(i))) {
                    throw error("Leading zeros are not allowed");
                }
            } else if (Character.isDigit(s.charAt(i))) {
                while (!atEnd() && Character.isDigit(s.charAt(i))) {
                    i++;
                }
            } else {
                throw error("Invalid number");
            }
            boolean integral = true;
            if (!atEnd() && s.charAt(i) == '.') {
                integral = false;
                i++;
                if (atEnd() || !Character.isDigit(s.charAt(i))) {
                    throw error("Digits expected after decimal point");
                }
                while (!atEnd() && Character.isDigit(s.charAt(i))) {
                    i++;
                }
            }
            if (!atEnd() && (s.charAt(i) == 'e' || s.charAt(i) == 'E')) {
                integral = false;
                i++;
                if (!atEnd() && (s.charAt(i) == '+' || s.charAt(i) == '-')) {
                    i++;
                }
                if (atEnd() || !Character.isDigit(s.charAt(i))) {
                    throw error("Digits expected in exponent");
                }
                while (!atEnd() && Character.isDigit(s.charAt(i))) {
                    i++;
                }
            }
            String n = s.substring(start, i);
            if (integral) {
                try {
                    return Long.parseLong(n);
                } catch (NumberFormatException e) {
                    return new BigDecimal(n);
                }
            }
            double d = Double.parseDouble(n);
            if (Double.isInfinite(d)) {
                throw error("Number out of range");
            }
            return d;
        }

        private static String printable(char c) {
            return c < 0x20 || c == 0x7f ? String.format("\\u%04x", (int) c) : String.valueOf(c);
        }
    }

    // ----------------------------------------------------------------- write

    /** Writes maps, collections, strings, numbers, booleans and null. Anything else is rejected. */
    public static String write(Object value) {
        StringBuilder sb = new StringBuilder();
        writeValue(sb, value, 0);
        return sb.toString();
    }

    private static void writeValue(StringBuilder sb, Object v, int depth) {
        if (depth > MAX_DEPTH) {
            throw new JsonException("Value is nested too deeply to write");
        }
        if (v == null) {
            sb.append("null");
        } else if (v instanceof String str) {
            writeString(sb, str);
        } else if (v instanceof Boolean b) {
            sb.append(b ? "true" : "false");
        } else if (v instanceof Double || v instanceof Float) {
            double d = ((Number) v).doubleValue();
            if (Double.isNaN(d) || Double.isInfinite(d)) {
                throw new JsonException("NaN and Infinity cannot be written as JSON");
            }
            sb.append(d == Math.rint(d) && Math.abs(d) < 1e15 ? Long.toString((long) d) : Double.toString(d));
        } else if (v instanceof Integer || v instanceof Long || v instanceof Short || v instanceof Byte
                || v instanceof BigDecimal || v instanceof java.math.BigInteger) {
            sb.append(v.toString());
        } else if (v instanceof Map<?, ?> m) {
            sb.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> e : m.entrySet()) {
                if (!(e.getKey() instanceof String key)) {
                    throw new JsonException("Object keys must be strings");
                }
                if (!first) {
                    sb.append(',');
                }
                first = false;
                writeString(sb, key);
                sb.append(':');
                writeValue(sb, e.getValue(), depth + 1);
            }
            sb.append('}');
        } else if (v instanceof Collection<?> c) {
            sb.append('[');
            boolean first = true;
            for (Object o : c) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                writeValue(sb, o, depth + 1);
            }
            sb.append(']');
        } else if (v instanceof Enum<?> e) {
            writeString(sb, e.name());
        } else {
            throw new JsonException("Cannot write " + v.getClass().getSimpleName() + " as JSON");
        }
    }

    private static void writeString(StringBuilder sb, String s) {
        sb.append('"');
        for (int k = 0; k < s.length(); k++) {
            char c = s.charAt(k);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '<' -> sb.append("\\u003c"); // keeps JSON safe if ever embedded in HTML
                case ' ' -> sb.append("\\u2028");
                case ' ' -> sb.append("\\u2029");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else if (Character.isSurrogate(c)) {
                        boolean paired = Character.isHighSurrogate(c) && k + 1 < s.length()
                                && Character.isLowSurrogate(s.charAt(k + 1));
                        if (paired) {
                            sb.append(c).append(s.charAt(++k));
                        } else {
                            sb.append("\\ufffd"); // never emit an unpaired surrogate
                        }
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
    }
}
