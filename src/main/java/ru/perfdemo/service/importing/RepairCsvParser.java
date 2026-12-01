package ru.perfdemo.service.importing;

import org.springframework.stereotype.Component;
import ru.perfdemo.entity.RepairKind;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Разбирает файл загрузки ремонтов. Формат: UTF-8, разделитель «;», первая строка — заголовок
 * {@code act_number;wagon_number;depot_code;kind;start_date;end_date;work_code;quantity}.
 * Одна строка — одна работа; строки одного акта образуют один ремонт, реквизиты ремонта
 * берутся из первой строки акта. Вид ремонта — DEPOT, CAPITAL или CURRENT; даты — ГГГГ-ММ-ДД;
 * дата окончания может быть пустой.
 */
@Component
public class RepairCsvParser {

    static final String HEADER = "act_number;wagon_number;depot_code;kind;start_date;end_date;work_code;quantity";

    private static final String BOM = "﻿";

    public record WorkLine(String workCode, int quantity) {
    }

    public record RepairLine(int lineNumber, String actNumber, String wagonNumber, String depotCode,
                             RepairKind kind, LocalDate startDate, LocalDate endDate, List<WorkLine> works) {
    }

    public record ParseResult(List<RepairLine> repairs, List<String> errors) {
    }

    public ParseResult parse(InputStream input) {
        Map<String, RepairLine> repairs = new LinkedHashMap<>();
        List<String> errors = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String header = reader.readLine();
            if (header == null || !HEADER.equals(header.replace(BOM, "").trim())) {
                errors.add("Строка 1: ожидается заголовок " + HEADER);
                return new ParseResult(List.of(), errors);
            }
            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }
                try {
                    addLine(repairs, lineNumber, line);
                } catch (IllegalArgumentException | DateTimeParseException e) {
                    errors.add("Строка " + lineNumber + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return new ParseResult(List.copyOf(repairs.values()), errors);
    }

    private void addLine(Map<String, RepairLine> repairs, int lineNumber, String line) {
        String[] fields = line.split(";", -1);
        if (fields.length != 8) {
            throw new IllegalArgumentException("ожидается 8 полей, получено " + fields.length);
        }
        String actNumber = required(fields[0], "номер акта");
        WorkLine work = new WorkLine(required(fields[6], "код вида работы"), Integer.parseInt(fields[7].trim()));
        if (work.quantity() <= 0) {
            throw new IllegalArgumentException("количество должно быть положительным");
        }
        RepairLine repair = repairs.get(actNumber);
        if (repair == null) {
            RepairKind kind = RepairKind.fromId(fields[3].trim());
            if (kind == null) {
                throw new IllegalArgumentException("неизвестный вид ремонта " + fields[3]);
            }
            repair = new RepairLine(lineNumber, actNumber, required(fields[1], "номер вагона"),
                    required(fields[2], "код депо"), kind, LocalDate.parse(fields[4].trim()),
                    fields[5].isBlank() ? null : LocalDate.parse(fields[5].trim()), new ArrayList<>());
            repairs.put(actNumber, repair);
        }
        repair.works().add(work);
    }

    private static String required(String value, String name) {
        if (value.isBlank()) {
            throw new IllegalArgumentException("не заполнено поле «" + name + "»");
        }
        return value.trim();
    }
}
