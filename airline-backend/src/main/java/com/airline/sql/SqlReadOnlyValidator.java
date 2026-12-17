package com.airline.sql;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.util.TablesNamesFinder;

/** Parses the complete statement, then applies an allowlist to every referenced table and function. */
@Component
public class SqlReadOnlyValidator {
    private static final int MAX_SQL_LENGTH = 20_000;
    private static final Set<String> ALLOWED_TABLES = Set.of(
            "aircraft", "airport", "baggage", "baggage_item", "baggage_status_history",
            "boarding_pass", "booking", "booking_passenger", "cancellation_refund", "check_in",
            "flight", "notification", "passenger", "passenger_emails", "passenger_phones",
            "payment", "seat", "terminal", "ticket");
    private static final Set<String> BLOCKED_IDENTIFIERS = Set.of(
            "password", "password_hash", "passwordhash", "passwd", "secret", "jwt_secret",
            "access_token", "refresh_token", "private_key", "api_key");
    private static final Set<String> ALLOWED_FUNCTIONS = Set.of(
            "abs", "acos", "adddate", "addtime", "ascii", "asin", "atan", "atan2", "avg",
            "bin", "bit_length", "cast", "ceil", "ceiling", "char_length", "character_length",
            "coalesce", "concat", "concat_ws", "convert", "cos", "cot", "count", "curdate",
            "current_date", "current_time", "current_timestamp", "date", "datediff", "date_add",
            "date_format", "date_sub", "day", "dayname", "dayofmonth", "dayofweek", "dayofyear",
            "degrees", "dense_rank", "exp", "extract", "first_value", "floor", "format",
            "greatest", "group_concat", "hour", "if", "ifnull", "json_array", "json_arrayagg",
            "json_contains", "json_extract", "json_length", "json_object", "json_objectagg",
            "json_unquote", "lag", "last_day", "last_value", "lead", "least", "left", "length",
            "ln", "locate", "log", "log10", "log2", "lower", "lpad", "ltrim", "max", "mid",
            "min", "minute", "mod", "month", "monthname", "now", "nullif", "nth_value", "ntile",
            "oct", "octet_length", "over", "percent_rank", "pi", "pow", "power", "quarter",
            "radians", "rand", "rank", "repeat", "replace", "reverse", "right", "round", "rpad",
            "rtrim", "row_number", "second", "sign", "sin", "space", "sqrt", "std", "stddev",
            "stddev_pop", "stddev_samp", "str_to_date", "substr", "substring", "substring_index",
            "sum", "tan", "time", "timediff", "timestamp", "timestampdiff", "to_days", "trim",
            "truncate", "unix_timestamp", "upper", "variance", "var_pop", "var_samp", "week",
            "weekday", "year", "yearweek", "decimal", "datetime", "signed", "unsigned");
    private static final Set<String> NON_FUNCTION_PARENS = Set.of(
            "all", "and", "as", "by", "case", "distinct", "else", "except", "exists", "fetch",
            "from", "having", "in", "intersect", "join", "limit", "not", "offset", "on", "or",
            "order", "over", "partition", "select", "then", "union", "values", "when", "where",
            "window", "decimal", "numeric", "char", "varchar", "binary", "date", "datetime", "time",
            "signed", "unsigned");

    public void validate(String sql) {
        if (sql == null || sql.isBlank()) throw badRequest("Enter a SELECT query.");
        if (sql.length() > MAX_SQL_LENGTH) throw badRequest("The query exceeds the 20,000 character limit.");

        final List<Statement> statements;
        try {
            statements = CCJSqlParserUtil.parseStatements(sql).getStatements();
        } catch (Exception exception) {
            throw badRequest("The SQL could not be parsed. Check its syntax and parameter markers.");
        }
        if (statements.size() != 1 || !(statements.get(0) instanceof Select)) {
            throw badRequest("Only one SELECT statement is allowed.");
        }

        List<Token> tokens = tokenize(sql);
        if (tokens.isEmpty() || "with".equals(tokens.get(0).value().toLowerCase(Locale.ROOT))) {
            throw badRequest("Common table expressions are not supported in the SQL Workspace.");
        }
        validateTokens(tokens);
        validateTables(sql);
    }

    private void validateTables(String sql) {
        try {
            for (String tableName : TablesNamesFinder.findTables(sql)) {
                String normalized = tableName.replace("`", "").toLowerCase(Locale.ROOT);
                // Qualified names are deliberately disallowed so system schemas cannot be reached.
                if (normalized.contains(".") || !ALLOWED_TABLES.contains(normalized)) {
                    throw badRequest("The query references a table outside the airline data allowlist.");
                }
            }
        } catch (ResponseStatusException exception) {
            throw exception;
        } catch (Exception exception) {
            throw badRequest("The SQL table references could not be validated.");
        }
    }

    private void validateTokens(List<Token> tokens) {
        int semicolons = 0;
        for (int index = 0; index < tokens.size(); index++) {
            Token token = tokens.get(index);
            String value = token.value().toLowerCase(Locale.ROOT);
            if (token.kind() == TokenKind.SYMBOL && ";".equals(value)) {
                semicolons++;
                if (index != tokens.size() - 1 || semicolons > 1) {
                    throw badRequest("Multiple SQL statements are not allowed.");
                }
            }
            if (token.kind() == TokenKind.SYMBOL && ("@".equals(value) || ":=".equals(value))) {
                throw badRequest("SQL variables and assignment expressions are not allowed.");
            }
            if (token.kind() != TokenKind.WORD && token.kind() != TokenKind.QUOTED_IDENTIFIER) continue;
            if (BLOCKED_IDENTIFIERS.contains(value)) {
                throw badRequest("Credential and secret columns are not available in the SQL Workspace.");
            }
            if (Set.of("into", "outfile", "dumpfile", "lock").contains(value)) {
                throw badRequest("File output and locking clauses are not allowed.");
            }
            if ("for".equals(value) && index + 1 < tokens.size()) {
                String next = tokens.get(index + 1).value().toLowerCase(Locale.ROOT);
                if ("update".equals(next) || "share".equals(next)) {
                    throw badRequest("Locking clauses are not allowed.");
                }
            }
            if (index + 1 < tokens.size() && "(".equals(tokens.get(index + 1).value())) {
                if (index > 0 && ".".equals(tokens.get(index - 1).value())) {
                    throw badRequest("Schema-qualified function calls are not allowed.");
                }
                if (!NON_FUNCTION_PARENS.contains(value) && !ALLOWED_FUNCTIONS.contains(value)) {
                    throw badRequest("The query uses a function that is not allowed in read-only queries.");
                }
            }
        }
    }

    private List<Token> tokenize(String sql) {
        List<Token> result = new ArrayList<>();
        int index = 0;
        while (index < sql.length()) {
            char current = sql.charAt(index);
            if (Character.isWhitespace(current)) { index++; continue; }
            boolean mysqlDashComment = current == '-' && index + 1 < sql.length()
                    && sql.charAt(index + 1) == '-'
                    && (index + 2 == sql.length() || Character.isWhitespace(sql.charAt(index + 2))
                            || Character.isISOControl(sql.charAt(index + 2)));
            if (current == '#' || mysqlDashComment) {
                while (index < sql.length() && sql.charAt(index) != '\n' && sql.charAt(index) != '\r') index++;
                continue;
            }
            if (current == '/' && index + 1 < sql.length() && sql.charAt(index + 1) == '*') {
                if (index + 2 < sql.length() && (sql.charAt(index + 2) == '!' || sql.charAt(index + 2) == '+')) {
                    throw badRequest("Executable SQL comments and optimizer hints are not allowed.");
                }
                int end = sql.indexOf("*/", index + 2);
                index = end < 0 ? sql.length() : end + 2;
                continue;
            }
            if (current == '\'' || current == '"' || current == '`') {
                char quote = current;
                int start = index++;
                StringBuilder content = new StringBuilder();
                while (index < sql.length()) {
                    char next = sql.charAt(index++);
                    if (next == '\\' && quote != '`' && index < sql.length()) {
                        content.append(sql.charAt(index++));
                    } else if (next == quote) {
                        if (index < sql.length() && sql.charAt(index) == quote) {
                            content.append(quote); index++;
                        } else break;
                    } else content.append(next);
                }
                if (quote != '\'') result.add(new Token(content.toString(), TokenKind.QUOTED_IDENTIFIER));
                else result.add(new Token("<literal@" + start + ">", TokenKind.STRING));
                continue;
            }
            if (Character.isLetter(current) || current == '_' || current == '$') {
                int start = index++;
                while (index < sql.length()) {
                    char next = sql.charAt(index);
                    if (!Character.isLetterOrDigit(next) && next != '_' && next != '$') break;
                    index++;
                }
                result.add(new Token(sql.substring(start, index), TokenKind.WORD));
                continue;
            }
            if (current == ':' && index + 1 < sql.length() && sql.charAt(index + 1) == '=') {
                result.add(new Token(":=", TokenKind.SYMBOL)); index += 2; continue;
            }
            result.add(new Token(String.valueOf(current), TokenKind.SYMBOL));
            index++;
        }
        return result;
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private enum TokenKind { WORD, QUOTED_IDENTIFIER, STRING, SYMBOL }
    private record Token(String value, TokenKind kind) {}
}
