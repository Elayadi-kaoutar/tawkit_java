package com.mosquee.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Serialiseur et analyseur JSON minimaliste sans dependance externe.
 * Sert a exporter et importer la configuration versionnee de la mosquee.
 */
public final class JsonUtil {

    private JsonUtil() {
    }

    public static String toPrettyJson(Object value) {
        StringBuilder sb = new StringBuilder();
        writeValue(sb, value, 0);
        return sb.toString();
    }

    public static Object parse(String json) {
        if (json == null) {
            throw new IllegalArgumentException("Le contenu JSON est null.");
        }
        Parser parser = new Parser(json);
        Object result = parser.parseValue();
        parser.skipWhitespace();
        if (!parser.isEnd()) {
            throw new IllegalArgumentException("Caracteres inattendus en fin de JSON.");
        }
        return result;
    }

    private static void writeValue(StringBuilder sb, Object value, int indent) {
        if (value == null) {
            sb.append("null");
        } else if (value instanceof String s) {
            writeString(sb, s);
        } else if (value instanceof Number || value instanceof Boolean) {
            sb.append(value);
        } else if (value instanceof Map<?, ?> map) {
            writeObject(sb, map, indent);
        } else if (value instanceof List<?> list) {
            writeArray(sb, list, indent);
        } else {
            writeString(sb, value.toString());
        }
    }

    private static void writeObject(StringBuilder sb, Map<?, ?> map, int indent) {
        sb.append('{');
        if (map.isEmpty()) {
            sb.append('}');
            return;
        }
        sb.append('\n');
        int i = 0;
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            appendIndent(sb, indent + 2);
            writeString(sb, String.valueOf(entry.getKey()));
            sb.append(": ");
            writeValue(sb, entry.getValue(), indent + 2);
            if (++i < map.size()) {
                sb.append(',');
            }
            sb.append('\n');
        }
        appendIndent(sb, indent);
        sb.append('}');
    }

    private static void writeArray(StringBuilder sb, List<?> list, int indent) {
        sb.append('[');
        if (list.isEmpty()) {
            sb.append(']');
            return;
        }
        sb.append('\n');
        for (int i = 0; i < list.size(); i++) {
            appendIndent(sb, indent + 2);
            writeValue(sb, list.get(i), indent + 2);
            if (i + 1 < list.size()) {
                sb.append(',');
            }
            sb.append('\n');
        }
        appendIndent(sb, indent);
        sb.append(']');
    }

    private static void writeString(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
    }

    private static void appendIndent(StringBuilder sb, int spaces) {
        sb.append(" ".repeat(Math.max(0, spaces)));
    }

    private static final class Parser {
        private final String input;
        private int pos;

        Parser(String input) {
            this.input = input;
        }

        boolean isEnd() {
            return pos >= input.length();
        }

        void skipWhitespace() {
            while (!isEnd() && Character.isWhitespace(input.charAt(pos))) {
                pos++;
            }
        }

        Object parseValue() {
            skipWhitespace();
            if (isEnd()) {
                throw new IllegalArgumentException("Fin de JSON inattendue.");
            }
            char c = input.charAt(pos);
            return switch (c) {
                case '{' -> parseObject();
                case '[' -> parseArray();
                case '"' -> parseString();
                case 't', 'f' -> parseBoolean();
                case 'n' -> parseNull();
                default -> parseNumber();
            };
        }

        Map<String, Object> parseObject() {
            expect('{');
            Map<String, Object> map = new LinkedHashMap<>();
            skipWhitespace();
            if (peek('}')) {
                pos++;
                return map;
            }
            while (true) {
                skipWhitespace();
                String key = parseString();
                skipWhitespace();
                expect(':');
                Object val = parseValue();
                map.put(key, val);
                skipWhitespace();
                if (peek(',')) {
                    pos++;
                } else if (peek('}')) {
                    pos++;
                    break;
                } else {
                    throw error("',' ou '}' attendu dans l'objet JSON");
                }
            }
            return map;
        }

        List<Object> parseArray() {
            expect('[');
            List<Object> list = new ArrayList<>();
            skipWhitespace();
            if (peek(']')) {
                pos++;
                return list;
            }
            while (true) {
                list.add(parseValue());
                skipWhitespace();
                if (peek(',')) {
                    pos++;
                } else if (peek(']')) {
                    pos++;
                    break;
                } else {
                    throw error("',' ou ']' attendu dans le tableau JSON");
                }
            }
            return list;
        }

        String parseString() {
            expect('"');
            StringBuilder sb = new StringBuilder();
            while (!isEnd()) {
                char c = input.charAt(pos++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\') {
                    if (isEnd()) {
                        throw error("Sequence d'echappement incomplete");
                    }
                    char esc = input.charAt(pos++);
                    switch (esc) {
                        case '"', '\\', '/' -> sb.append(esc);
                        case 'b' -> sb.append('\b');
                        case 'f' -> sb.append('\f');
                        case 'n' -> sb.append('\n');
                        case 'r' -> sb.append('\r');
                        case 't' -> sb.append('\t');
                        case 'u' -> {
                            if (pos + 4 > input.length()) {
                                throw error("Code Unicode \\u invalide");
                            }
                            String hex = input.substring(pos, pos + 4);
                            sb.append((char) Integer.parseInt(hex, 16));
                            pos += 4;
                        }
                        default -> throw error("Echappement inconnu : \\" + esc);
                    }
                } else {
                    sb.append(c);
                }
            }
            throw error("Chaine JSON non fermee");
        }

        Boolean parseBoolean() {
            if (input.startsWith("true", pos)) {
                pos += 4;
                return Boolean.TRUE;
            }
            if (input.startsWith("false", pos)) {
                pos += 5;
                return Boolean.FALSE;
            }
            throw error("Booleen invalide");
        }

        Object parseNull() {
            if (input.startsWith("null", pos)) {
                pos += 4;
                return null;
            }
            throw error("Valeur null invalide");
        }

        Number parseNumber() {
            int start = pos;
            if (peek('-')) {
                pos++;
            }
            while (!isEnd() && Character.isDigit(input.charAt(pos))) {
                pos++;
            }
            boolean isFloat = false;
            if (!isEnd() && input.charAt(pos) == '.') {
                isFloat = true;
                pos++;
                while (!isEnd() && Character.isDigit(input.charAt(pos))) {
                    pos++;
                }
            }
            if (!isEnd() && (input.charAt(pos) == 'e' || input.charAt(pos) == 'E')) {
                isFloat = true;
                pos++;
                if (!isEnd() && (input.charAt(pos) == '+' || input.charAt(pos) == '-')) {
                    pos++;
                }
                while (!isEnd() && Character.isDigit(input.charAt(pos))) {
                    pos++;
                }
            }
            String token = input.substring(start, pos);
            if (token.isEmpty() || "-".equals(token)) {
                throw error("Nombre JSON invalide");
            }
            return isFloat ? Double.parseDouble(token) : Long.parseLong(token);
        }

        boolean peek(char expected) {
            return !isEnd() && input.charAt(pos) == expected;
        }

        void expect(char expected) {
            if (isEnd() || input.charAt(pos) != expected) {
                throw error("Caractere '" + expected + "' attendu");
            }
            pos++;
        }

        IllegalArgumentException error(String message) {
            return new IllegalArgumentException(message + " a la position " + pos);
        }
    }
}
