package com.example.psa.backup;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Reads a data.sql written by {@link SqlDump} without running it as SQL: only the shapes the dump
 * writes are accepted, and their values come back as plain strings for prepared statements.
 * Anything else (a DROP, a function call, a typo) is refused, so an edited file can't run commands.
 */
public final class SqlDumpReader {
    /** One parsed statement; the restore turns it into a parameterised INSERT or UPDATE. */
    public sealed interface Command permits Insert, Update {}

    /** INSERT INTO "table" ("a", "b") VALUES (...), (...). A null value is SQL NULL. */
    public record Insert(String table, List<String> columns, boolean overriding, List<List<String>> rows) implements Command {}

    /** UPDATE "table" SET "a" = v WHERE "id" = v. */
    public record Update(String table, List<String> setColumns, List<String> setValues,
                         List<String> keyColumns, List<String> keyValues) implements Command {}

    public static class FormatException extends RuntimeException {
        public FormatException(String message) { super(message); }
    }

    private SqlDumpReader() {}

    /** Calls {@code sink} for every INSERT and UPDATE, in file order. */
    public static void read(Reader in, Consumer<Command> sink) throws IOException {
        StringBuilder stmt = new StringBuilder();
        int c;
        boolean inString = false, inIdent = false, inComment = false;
        int line = 1, startLine = 1;
        while ((c = in.read()) != -1) {
            char ch = (char) c;
            if (ch == '\n') line++;
            if (inComment) {
                if (ch == '\n') inComment = false;
                continue;
            }
            if (inString) {
                stmt.append(ch);
                if (ch == '\'') inString = false; // a doubled '' re-enters on the next quote
                continue;
            }
            if (inIdent) {
                stmt.append(ch);
                if (ch == '"') inIdent = false;
                continue;
            }
            if (ch == '-' && stmt.length() > 0 && stmt.charAt(stmt.length() - 1) == '-') {
                stmt.setLength(stmt.length() - 1);
                inComment = true;
                continue;
            }
            if (ch == ';') {
                handle(stmt.toString(), startLine, sink);
                stmt.setLength(0);
                startLine = line;
                continue;
            }
            if (ch == '\'') inString = true;
            if (ch == '"') inIdent = true;
            if (stmt.isEmpty() && Character.isWhitespace(ch)) {
                startLine = line;
                continue;
            }
            stmt.append(ch);
        }
        if (inString || inIdent) throw new FormatException("data.sql ends inside a quoted value.");
        if (!stmt.toString().isBlank()) throw new FormatException("data.sql ends without a closing ';'.");
    }

    private static void handle(String text, int line, Consumer<Command> sink) {
        List<Token> tokens = tokenize(text, line);
        if (tokens.isEmpty()) return;
        Parser p = new Parser(tokens, line);
        String first = p.peekWord();
        switch (first) {
            case "BEGIN", "COMMIT" -> {
                p.word(first);
                p.end();
            }
            case "SET" -> {
                p.word("SET");
                p.word("STANDARD_CONFORMING_STRINGS");
                p.punct('=');
                p.word("ON");
                p.end();
            }
            case "TRUNCATE" -> {
                // the restore empties every table itself; only check the shape
                p.word("TRUNCATE");
                p.word("TABLE");
                p.ident();
                while (p.tryPunct(',')) p.ident();
                p.word("RESTART");
                p.word("IDENTITY");
                p.end();
            }
            case "SELECT" -> {
                // sequence positions: the restore recomputes them, so only check the shape
                p.word("SELECT");
                p.word("SETVAL");
                for (Token t : tokens.subList(2, tokens.size())) {
                    if (t.kind == Kind.WORD && !List.of("PG_GET_SERIAL_SEQUENCE", "COALESCE", "SELECT", "MAX",
                            "FROM", "FALSE", "TRUE").contains(t.upper())) {
                        throw p.error("unexpected " + t.text);
                    }
                }
            }
            case "INSERT" -> sink.accept(parseInsert(p));
            case "UPDATE" -> sink.accept(parseUpdate(p));
            default -> throw p.error("only INSERT and UPDATE statements are accepted, found " + first);
        }
    }

    private static Insert parseInsert(Parser p) {
        p.word("INSERT");
        p.word("INTO");
        String table = p.ident();
        p.punct('(');
        List<String> cols = new ArrayList<>();
        do cols.add(p.ident()); while (p.tryPunct(','));
        p.punct(')');
        boolean overriding = false;
        if (p.tryWord("OVERRIDING")) {
            p.word("SYSTEM");
            p.word("VALUE");
            overriding = true;
        }
        p.word("VALUES");
        List<List<String>> rows = new ArrayList<>();
        do {
            p.punct('(');
            List<String> row = new ArrayList<>(cols.size());
            do row.add(p.value()); while (p.tryPunct(','));
            p.punct(')');
            if (row.size() != cols.size()) throw p.error("a row of " + table + " has " + row.size()
                    + " values for " + cols.size() + " columns");
            rows.add(row);
        } while (p.tryPunct(','));
        p.end();
        return new Insert(table, cols, overriding, rows);
    }

    private static Update parseUpdate(Parser p) {
        p.word("UPDATE");
        String table = p.ident();
        p.word("SET");
        List<String> setCols = new ArrayList<>(), setVals = new ArrayList<>();
        do {
            setCols.add(p.ident());
            p.punct('=');
            setVals.add(p.value());
        } while (p.tryPunct(','));
        p.word("WHERE");
        List<String> keyCols = new ArrayList<>(), keyVals = new ArrayList<>();
        do {
            keyCols.add(p.ident());
            p.punct('=');
            String v = p.value();
            if (v == null) throw p.error("a key can't be NULL");
            keyVals.add(v);
        } while (p.tryWord("AND"));
        p.end();
        return new Update(table, setCols, setVals, keyCols, keyVals);
    }

    // ---- tokens ----

    private enum Kind { WORD, IDENT, STRING, NUMBER, PUNCT }

    private record Token(Kind kind, String text) {
        String upper() { return text.toUpperCase(Locale.ROOT); }
    }

    private static List<Token> tokenize(String s, int line) {
        List<Token> out = new ArrayList<>();
        int i = 0, n = s.length();
        while (i < n) {
            char ch = s.charAt(i);
            if (Character.isWhitespace(ch)) { i++; continue; }
            if (ch == '\'' || ch == '"') {
                StringBuilder sb = new StringBuilder();
                int j = i + 1;
                while (true) {
                    if (j >= n) throw new FormatException("Line " + line + ": unclosed quote.");
                    char d = s.charAt(j);
                    if (d == ch) {
                        if (j + 1 < n && s.charAt(j + 1) == ch) { sb.append(ch); j += 2; continue; }
                        break;
                    }
                    sb.append(d);
                    j++;
                }
                out.add(new Token(ch == '\'' ? Kind.STRING : Kind.IDENT, sb.toString()));
                i = j + 1;
            } else if (Character.isLetter(ch) || ch == '_') {
                int j = i;
                while (j < n && (Character.isLetterOrDigit(s.charAt(j)) || s.charAt(j) == '_')) j++;
                out.add(new Token(Kind.WORD, s.substring(i, j)));
                i = j;
            } else if (Character.isDigit(ch)) {
                int j = i;
                while (j < n && Character.isDigit(s.charAt(j))) j++;
                out.add(new Token(Kind.NUMBER, s.substring(i, j)));
                i = j;
            } else if ("(),=+".indexOf(ch) >= 0) {
                out.add(new Token(Kind.PUNCT, String.valueOf(ch)));
                i++;
            } else {
                throw new FormatException("Line " + line + ": unexpected character '" + ch + "'.");
            }
        }
        return out;
    }

    private static final class Parser {
        private final List<Token> tokens;
        private final int line;
        private int pos;

        Parser(List<Token> tokens, int line) {
            this.tokens = tokens;
            this.line = line;
        }

        FormatException error(String what) {
            return new FormatException("data.sql line " + line + ": " + what + ".");
        }

        private Token next() {
            if (pos >= tokens.size()) throw error("the statement ends too early");
            return tokens.get(pos++);
        }

        String peekWord() {
            Token t = tokens.get(pos);
            if (t.kind != Kind.WORD) throw error("unexpected " + t.text);
            return t.upper();
        }

        void word(String expected) {
            Token t = next();
            if (t.kind != Kind.WORD || !t.upper().equals(expected)) throw error("expected " + expected + ", found " + t.text);
        }

        boolean tryWord(String expected) {
            if (pos < tokens.size() && tokens.get(pos).kind == Kind.WORD && tokens.get(pos).upper().equals(expected)) {
                pos++;
                return true;
            }
            return false;
        }

        void punct(char expected) {
            Token t = next();
            if (t.kind != Kind.PUNCT || t.text.charAt(0) != expected) throw error("expected '" + expected + "', found " + t.text);
        }

        boolean tryPunct(char expected) {
            if (pos < tokens.size() && tokens.get(pos).kind == Kind.PUNCT && tokens.get(pos).text.charAt(0) == expected) {
                pos++;
                return true;
            }
            return false;
        }

        String ident() {
            Token t = next();
            if (t.kind != Kind.IDENT) throw error("expected a quoted name, found " + t.text);
            return t.text;
        }

        /** A 'literal' or NULL (returned as null). */
        String value() {
            Token t = next();
            if (t.kind == Kind.STRING) return t.text;
            if (t.kind == Kind.WORD && t.upper().equals("NULL")) return null;
            throw error("expected a quoted value or NULL, found " + t.text);
        }

        void end() {
            if (pos != tokens.size()) throw error("unexpected " + tokens.get(pos).text);
        }
    }
}
