import com.vector.json.Json;
import com.vector.json.JsonException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Tests for the small strict JSON reader/writer. Plain Java, exits non-zero on failure. */
public class JsonTests {
    static int passed = 0, failed = 0;

    static void check(boolean c, String name) {
        if (c) { passed++; System.out.println("  PASS  " + name); } else { failed++; System.out.println("  FAIL  " + name); }
    }

    static void rejects(String text, String name) {
        try {
            Json.parse(text);
            check(false, "rejects " + name);
        } catch (JsonException e) {
            check(true, "rejects " + name);
        }
    }

    public static void main(String[] args) {
        try {
            run(args);
        } catch (Throwable e) {
            failed++;
            System.out.println("  FAIL  unexpected exception: " + e);
            e.printStackTrace(System.out);
        }
        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }

    static void run(String[] args) {
        System.out.println("Malformed or unexpected input is rejected");
        rejects(null, "null text");
        rejects("", "empty text");
        rejects("   ", "whitespace only");
        rejects("{", "unterminated object");
        rejects("[1,2", "unterminated array");
        rejects("\"abc", "unterminated string");
        rejects("{\"a\":1,}", "trailing comma in object");
        rejects("[1,2,]", "trailing comma in array");
        rejects("{a:1}", "unquoted key");
        rejects("{'a':1}", "single quotes");
        rejects("{\"a\" 1}", "missing colon");
        rejects("{\"a\":1 \"b\":2}", "missing comma");
        rejects("{\"a\":1,\"a\":2}", "duplicate keys");
        rejects("[01]", "leading zero");
        rejects("[-]", "lone minus");
        rejects("[1.]", "decimal point without digits");
        rejects("[1e]", "exponent without digits");
        rejects("[NaN]", "NaN");
        rejects("[Infinity]", "Infinity");
        rejects("[1e400]", "number out of range");
        rejects("[tru]", "truncated literal");
        rejects("[True]", "capitalised literal");
        rejects("{} {}", "two top-level values");
        rejects("{}x", "trailing garbage");
        rejects("// c\n{}", "comments");
        rejects("[\"a\tb\"]", "raw tab inside string");
        rejects("[\"a\nb\"]", "raw newline inside string");
        rejects("[\"\\x41\"]", "invalid escape");
        rejects("[\"\\u12\"]", "short unicode escape");
        rejects("[\"\\u12G4\"]", "bad hex in unicode escape");
        rejects("[\"\\ud83d\"]", "unpaired high surrogate escape");
        rejects("[\"\\ude00\"]", "unpaired low surrogate escape");
        rejects("[\"\\ud83d\\u0041\"]", "high surrogate followed by non-surrogate");
        rejects("[\"\ud83d\"]", "raw unpaired surrogate");
        rejects("[".repeat(Json.MAX_DEPTH + 2) + "]".repeat(Json.MAX_DEPTH + 2), "nesting deeper than the limit");
        try {
            Json.parseObject("[1]");
            check(false, "parseObject rejects an array");
        } catch (JsonException e) {
            check(true, "parseObject rejects an array");
        }

        System.out.println("Valid input");
        check(Json.parse("[".repeat(Json.MAX_DEPTH) + "]".repeat(Json.MAX_DEPTH)) instanceof List, "nesting at the limit is accepted");
        Map<String, Object> m = Json.parseObject(" {\"a\" : null , \"b\":[true,false], \"c\":{}} ");
        check(m.containsKey("a") && m.get("a") == null, "null value is kept as a present key with null");
        check(m.get("b").equals(List.of(true, false)), "booleans parse");
        check(m.get("c") instanceof Map && ((Map<?, ?>) m.get("c")).isEmpty(), "empty object parses");
        check(new ArrayList<>(m.keySet()).equals(List.of("a", "b", "c")), "object key order is preserved");
        check(Json.parse("0").equals(0L) && Json.parse("-12").equals(-12L), "integers parse as Long");
        check(Json.parse("9223372036854775808").equals(new BigDecimal("9223372036854775808")), "too-large integer parses as BigDecimal");
        check(Json.parse("1.5").equals(1.5) && Json.parse("-2e3").equals(-2000.0) && Json.parse("1E-2").equals(0.01), "decimals and exponents parse as Double");

        System.out.println("Escaping and Unicode");
        check(Json.parse("\"\\\" \\\\ \\/ \\b \\f \\n \\r \\t\"").equals("\" \\ / \b \f \n \r \t"), "all simple escapes decode");
        check(Json.parse("\"\\u00e9\\u0C95\"").equals("é\u0C95"), "\\u escapes decode (Latin and Kannada)");
        check(Json.parse("\"\\ud83d\\ude00\"").equals("😀"), "surrogate-pair escape decodes to one emoji");
        check(Json.parse("\"ಕನ್ನಡ 😀 é\"").equals("ಕನ್ನಡ 😀 é"), "raw UTF-16 text including emoji is accepted");
        String tricky = "quote\" back\\ nl\n tab\t ctl\u0001 sep\u2028 lt< ಕನ್ನಡ 😀";
        String written = Json.write(tricky);
        check(!written.contains("\n") && !written.contains("\t") && !written.contains("\u0001") && !written.contains("\u2028")
                && !written.contains("<"), "writer escapes quotes, backslashes, control chars, line separators and <");
        check(Json.parse(written).equals(tricky), "string round-trips exactly through write and parse");
        check(Json.write("a\ud800b").equals("\"a\\ufffdb\""), "writer never emits an unpaired surrogate");

        System.out.println("Writer");
        Map<String, Object> obj = new LinkedHashMap<>();
        obj.put("n", null);
        obj.put("i", 42);
        obj.put("l", 7L);
        obj.put("d", 0.25);
        obj.put("whole", 3.0);
        obj.put("list", Arrays.asList(1, "x", null, true));
        obj.put("nested", Map.of("k", "v"));
        String w = Json.write(obj);
        check(w.equals("{\"n\":null,\"i\":42,\"l\":7,\"d\":0.25,\"whole\":3,\"list\":[1,\"x\",null,true],\"nested\":{\"k\":\"v\"}}"),
                "writes objects, arrays, numbers, booleans and null: " + w);
        check(Json.parse(w) instanceof Map, "writer output parses back");
        for (Object bad : new Object[]{Double.NaN, Double.POSITIVE_INFINITY, new Object(), Map.of(1, "x")}) {
            try {
                Json.write(bad);
                check(false, "writer rejects " + bad.getClass().getSimpleName());
            } catch (JsonException e) {
                check(true, "writer rejects " + (bad instanceof Double ? bad.toString() : bad instanceof Map ? "non-string keys" : "unsupported type"));
            }
        }
        Map<String, Object> cyclic = new HashMap<>();
        cyclic.put("self", cyclic);
        try {
            Json.write(cyclic);
            check(false, "writer rejects a cyclic structure");
        } catch (JsonException e) {
            check(true, "writer rejects a cyclic structure");
        }

    }
}
