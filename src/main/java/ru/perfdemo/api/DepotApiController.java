package ru.perfdemo.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.perfdemo.service.RepairCloseService;
import ru.perfdemo.service.WagonSummary;
import ru.perfdemo.service.WagonSummaryService;

import java.util.Map;

/**
 * REST API для сценариев воспроизведения: сводка по вагону и закрытие ремонта.
 * Доступ по HTTP Basic для пользователей приложения, права проверяются ролями Jmix.
 */
@RestController
@RequestMapping("/api")
public class DepotApiController {

    private final WagonSummaryService wagonSummaryService;
    private final RepairCloseService repairCloseService;

    public DepotApiController(WagonSummaryService wagonSummaryService, RepairCloseService repairCloseService) {
        this.wagonSummaryService = wagonSummaryService;
        this.repairCloseService = repairCloseService;
    }

    @GetMapping("/wagons/{number}/summary")
    public ResponseEntity<WagonSummary> wagonSummary(@PathVariable String number) {
        WagonSummary summary = wagonSummaryService.getSummary(number);
        return summary == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(summary);
    }

    @PostMapping("/repairs/{actNumber}/close")
    public ResponseEntity<RepairCloseService.Result> closeRepair(@PathVariable String actNumber) {
        return ResponseEntity.of(repairCloseService.closeByActNumber(actNumber));
    }

    @ExceptionHandler(RepairCloseService.RepairNotOpenException.class)
    public ResponseEntity<Map<String, String>> repairNotOpen(RepairCloseService.RepairNotOpenException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage()));
    }
}
