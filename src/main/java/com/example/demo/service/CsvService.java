package com.example.demo.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CsvService {
    private final Path csvPath = Path.of("data", "database.csv");
    private final ObjectMapper mapper = new ObjectMapper();
    private final Logger logger = LoggerFactory.getLogger(CsvService.class);

    public synchronized void save(Map<String, Object> payload) throws IOException {
        Files.createDirectories(csvPath.getParent());

        Map<String, String> row = payload.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, e -> {
                    try {
                        Object v = e.getValue();
                        if (v == null) return "";
                        if (v instanceof String || v instanceof Number || v instanceof Boolean) return String.valueOf(v);
                        return mapper.writeValueAsString(v);
                    } catch (Exception ex) {
                        return String.valueOf(e.getValue());
                    }
                }));

        if (!Files.exists(csvPath)) {
            try (BufferedWriter bw = Files.newBufferedWriter(csvPath)) {
                List<String> keys = new ArrayList<>(row.keySet());
                bw.write(String.join(",", escape(keys)));
                bw.newLine();
                bw.write(String.join(",", escape(keys.stream().map(row::get).collect(Collectors.toList()))));
                bw.newLine();
            }
            return;
        }

        List<String> header;
        List<Map<String, String>> existingRows = new ArrayList<>();
        try (BufferedReader br = Files.newBufferedReader(csvPath)) {
            String hdr = br.readLine();
            if (hdr == null) hdr = "";
            header = Arrays.stream(unescape(hdr)).collect(Collectors.toList());

            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = unescape(line);
                Map<String, String> m = new LinkedHashMap<>();
                for (int i = 0; i < header.size(); i++) {
                    String key = header.get(i);
                    String val = i < parts.length ? parts[i] : "";
                    m.put(key, val);
                }
                existingRows.add(m);
            }
        }

        Set<String> allKeys = new LinkedHashSet<>(header);
        boolean headerChanged = false;
        for (String k : row.keySet()) {
            if (!allKeys.contains(k)) {
                allKeys.add(k);
                headerChanged = true;
            }
        }

        if (headerChanged) {
            List<String> newHeader = new ArrayList<>(allKeys);
            try (BufferedWriter bw = Files.newBufferedWriter(csvPath)) {
                bw.write(String.join(",", escape(newHeader)));
                bw.newLine();
                for (Map<String, String> existing : existingRows) {
                    List<String> rowVals = new ArrayList<>();
                    for (String k : newHeader) rowVals.add(existing.getOrDefault(k, ""));
                    bw.write(String.join(",", escape(rowVals)));
                    bw.newLine();
                }
                List<String> newRowVals = new ArrayList<>();
                for (String k : newHeader) newRowVals.add(row.getOrDefault(k, ""));
                bw.write(String.join(",", escape(newRowVals)));
                bw.newLine();
            }
        } else {
            try (BufferedWriter bw = Files.newBufferedWriter(csvPath, java.nio.file.StandardOpenOption.APPEND)) {
                List<String> vals = header.stream().map(k -> row.getOrDefault(k, "")).collect(Collectors.toList());
                bw.write(String.join(",", escape(vals)));
                bw.newLine();
            }
        }
    }

    private List<String> escape(Collection<String> values) {
        return values.stream().map(this::escape).collect(Collectors.toList());
    }

    private String escape(String v) {
        if (v == null) return "";
        String s = v.replace("\"", "\"\"");
        if (s.contains(",") || s.contains("\n") || s.contains("\"")) {
            return "\"" + s + "\"";
        }
        return s;
    }

    private String[] unescape(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cur.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                out.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        out.add(cur.toString());
        return out.toArray(new String[0]);
    }
}
