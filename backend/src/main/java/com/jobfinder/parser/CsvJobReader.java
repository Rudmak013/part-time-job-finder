package com.jobfinder.parser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Reads the group's combined job CSV (and crawler CSVs with other column names).
 *
 * Handles quoted fields with commas, doubled quotes, line breaks inside quotes, CRLF line
 * endings and a UTF-8 byte-order mark. Each row is returned as a column-name -> value map using
 * the standard column names below, so CSVs written by different members' crawlers can be read
 * by one importer (column aliases follow Rudra's A2 CsvCombiner idea).
 */
public class CsvJobReader {

    public static final String COMPANY = "company";
    public static final String TITLE = "title";
    public static final String CATEGORY = "category";
    public static final String JOB_TYPE = "jobType";
    public static final String LOCATION = "location";
    public static final String POSTED = "posted";
    public static final String DESCRIPTION = "description";
    public static final String URL = "url";
    public static final String WAGE = "wage";

    private static final Map<String, String> ALIASES = new HashMap<>();
    static {
        alias(COMPANY, "company", "employer", "company name", "brand");
        alias(TITLE, "job title", "title", "position", "job");
        alias(CATEGORY, "category", "role", "job category", "function");
        alias(JOB_TYPE, "job type", "employment type", "type", "jobtype");
        alias(LOCATION, "location", "address", "city", "store location");
        alias(POSTED, "posted", "date posted", "posted date", "date");
        alias(DESCRIPTION, "description", "job description", "requirements");
        alias(URL, "job url", "url", "link", "job link", "job_url");
        alias(WAGE, "wage", "salary", "pay");
    }

    private static void alias(String standard, String... names) {
        for (String n : names) {
            ALIASES.put(n, standard);
        }
    }

    /** A parsed row (1-based line number of its first line) or a problem with it. */
    public record Row(int lineNumber, Map<String, String> values) {
    }

    public record Result(List<String> header, List<Row> rows, List<String> problems) {
    }

    public Result read(Reader input) throws IOException {
        // mark/reset is used to look one character ahead after a quote
        Reader reader = input.markSupported() ? input : new BufferedReader(input);
        List<List<String>> records = new ArrayList<>();
        List<Integer> lineNumbers = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        parse(reader, records, lineNumbers, problems);
        if (records.isEmpty()) {
            throw new IOException("The CSV file is empty");
        }
        List<String> header = records.get(0);
        Map<Integer, String> columnMap = new HashMap<>();
        for (int i = 0; i < header.size(); i++) {
            String key = header.get(i).replace("﻿", "").trim().toLowerCase(Locale.ROOT);
            String standard = ALIASES.get(key);
            if (standard != null && !columnMap.containsValue(standard)) {
                columnMap.put(i, standard);
            }
        }
        if (!columnMap.containsValue(TITLE) || !columnMap.containsValue(URL)) {
            throw new IOException("The CSV header must contain a job title and a job URL column; found " + header);
        }
        List<Row> rows = new ArrayList<>();
        for (int r = 1; r < records.size(); r++) {
            List<String> fields = records.get(r);
            int line = lineNumbers.get(r);
            if (fields.size() == 1 && fields.get(0).isBlank()) {
                continue;   // empty line
            }
            if (fields.size() != header.size()) {
                problems.add("Line " + line + ": expected " + header.size() + " fields but found " + fields.size() + "; row skipped");
                continue;
            }
            Map<String, String> values = new HashMap<>();
            for (Map.Entry<Integer, String> e : columnMap.entrySet()) {
                values.put(e.getValue(), fields.get(e.getKey()).trim());
            }
            rows.add(new Row(line, values));
        }
        return new Result(header, rows, problems);
    }

    // Character-by-character CSV state machine (RFC 4180 style)
    private void parse(Reader reader, List<List<String>> records, List<Integer> lineNumbers, List<String> problems)
            throws IOException {
        List<String> current = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        int line = 1;
        int recordStart = 1;
        int c;
        boolean first = true;
        while ((c = reader.read()) != -1) {
            if (first) {
                first = false;
                if (c == '﻿') {
                    continue;   // byte-order mark
                }
            }
            char ch = (char) c;
            if (quoted) {
                if (ch == '"') {
                    reader.mark(1);
                    int next = reader.read();
                    if (next == '"') {
                        field.append('"');      // doubled quote inside a quoted field
                    } else {
                        quoted = false;
                        if (next != -1) {
                            reader.reset();
                        }
                    }
                } else {
                    if (ch == '\n') {
                        line++;
                    }
                    field.append(ch);
                }
            } else if (ch == '"' && field.length() == 0) {
                quoted = true;
            } else if (ch == ',') {
                current.add(field.toString());
                field.setLength(0);
            } else if (ch == '\r') {
                // ignore; the \n ends the record
            } else if (ch == '\n') {
                current.add(field.toString());
                field.setLength(0);
                records.add(current);
                lineNumbers.add(recordStart);
                current = new ArrayList<>();
                line++;
                recordStart = line;
            } else {
                field.append(ch);
            }
        }
        if (quoted) {
            problems.add("Line " + recordStart + ": a quoted field is never closed; the rest of the file was read as one field");
        }
        if (field.length() > 0 || !current.isEmpty()) {
            current.add(field.toString());
            records.add(current);
            lineNumbers.add(recordStart);
        }
    }
}
