package com.smartwms.wms.util;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.Writer;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * CSV 导出：UTF-8 带 BOM，保证 Excel 直接打开不乱码；字段含逗号/引号/换行时按 RFC 4180 转义。
 */
public final class CsvUtil {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private CsvUtil() {
    }

    public static void export(HttpServletResponse response, String filename,
                              String[] headers, String[] keys, List<Map<String, Object>> rows) throws IOException {
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
        Writer writer = response.getWriter();
        writer.write('\uFEFF');
        writer.write(escapeLine(headers));
        writer.write("\r\n");
        for (Map<String, Object> row : rows) {
            String[] cells = new String[keys.length];
            for (int i = 0; i < keys.length; i++) {
                cells[i] = text(row.get(keys[i]));
            }
            writer.write(escapeLine(cells));
            writer.write("\r\n");
        }
        writer.flush();
    }

    private static String text(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof LocalDateTime time) {
            return time.format(DT);
        }
        if (value instanceof BigDecimal decimal) {
            return decimal.stripTrailingZeros().toPlainString();
        }
        if (value instanceof Double || value instanceof Float) {
            return new BigDecimal(String.valueOf(value)).stripTrailingZeros().toPlainString();
        }
        return String.valueOf(value);
    }

    private static String escapeLine(String[] cells) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            String cell = cells[i] == null ? "" : cells[i];
            if (cell.contains(",") || cell.contains("\"") || cell.contains("\n") || cell.contains("\r")) {
                sb.append('"').append(cell.replace("\"", "\"\"")).append('"');
            } else {
                sb.append(cell);
            }
        }
        return sb.toString();
    }
}
