package com.example.demo.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import java.io.BufferedWriter;
import java.io.IOException;
import java.lang.reflect.Field;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class ClassGeneratorService {
    private final Path srcDir = Path.of("generated-src");
    private final Path classesOut = Path.of("target", "generated-classes");
    private final Logger logger = LoggerFactory.getLogger(ClassGeneratorService.class);
    private final AtomicInteger counter = new AtomicInteger();

    public String generateFromPayload(Map<String, Object> payload) throws IOException {
        Files.createDirectories(srcDir);
        Files.createDirectories(classesOut);

        String className = "PayloadSchema" + Instant.now().toEpochMilli() + "_" + counter.incrementAndGet();
        String packageName = "com.example.demo.generated";
        Path packageDir = srcDir.resolve(packageName.replace('.', '/'));
        Files.createDirectories(packageDir);
        Path javaFile = packageDir.resolve(className + ".java");

        StringBuilder sb = new StringBuilder();
        sb.append("package ").append(packageName).append(";\n\n");
        sb.append("public class ").append(className).append(" {\n");
        for (String k : payload.keySet()) {
            String fname = sanitize(k);
            sb.append("    public String ").append(fname).append(";\n");
        }
        sb.append("\n    public String toString() {\n");
        sb.append("        return \"" + className + "[\" + ");
        boolean first = true;
        for (String k : payload.keySet()) {
            String fname = sanitize(k);
            if (!first) sb.append(" + \", \" + ");
            sb.append("\"" + fname + "=\" + ").append(fname);
            first = false;
        }
        sb.append(" + \"]\";\n    }\n");
        sb.append("}\n");

        try (BufferedWriter bw = Files.newBufferedWriter(javaFile)) {
            bw.write(sb.toString());
        }

        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            logger.warn("No system JavaCompiler available (running on JRE?). Skipping compile.");
            return packageName + "." + className + " (source written but not compiled)";
        }

        String[] args = new String[]{javaFile.toString(), "-d", classesOut.toString()};
        int res = compiler.run(null, null, null, args);
        if (res != 0) {
            logger.warn("Compilation returned non-zero: {}", res);
            return packageName + "." + className + " (generated, compile failed)";
        }

        try (URLClassLoader cl = new URLClassLoader(new URL[]{classesOut.toUri().toURL()}, this.getClass().getClassLoader())) {
            Class<?> c = cl.loadClass(packageName + "." + className);
            Object inst = c.getDeclaredConstructor().newInstance();
            for (Map.Entry<String, Object> e : payload.entrySet()) {
                String fname = sanitize(e.getKey());
                try {
                    Field f = c.getField(fname);
                    f.set(inst, e.getValue() == null ? null : String.valueOf(e.getValue()));
                } catch (NoSuchFieldException ex) {
                }
            }
            logger.info("Loaded and instantiated class {}", c.getName());
            return c.getName();
        } catch (Exception ex) {
            logger.warn("Could not load/instantiate generated class", ex);
            return packageName + "." + className + " (compiled but load failed)";
        }
    }

    private String sanitize(String k) {
        if (k == null || k.isBlank()) return "field";
        String s = k.replaceAll("[^A-Za-z0-9_]", "_");
        if (!Character.isJavaIdentifierStart(s.charAt(0))) s = "f_" + s;
        return s;
    }
}
