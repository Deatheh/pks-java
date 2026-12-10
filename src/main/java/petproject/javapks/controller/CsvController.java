package petproject.javapks.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import petproject.javapks.dto.response.ImportResultDto;
import petproject.javapks.exception.ImportValidationException;
import petproject.javapks.service.ImportService;

@RestController
@RequestMapping("/api/v1/csv")
@RequiredArgsConstructor
public class CsvController {

    private final ImportService importService;

    @PostMapping("/users")
    public ResponseEntity<ImportResultDto> importUsers(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "delimiter", defaultValue = ",") char delimiter,
            @RequestParam(value = "dryRun", defaultValue = "false") boolean dryRun) {
        try {
            ImportResultDto result = importService.importUsers(file, delimiter, dryRun);
            return ResponseEntity.ok(result);
        } catch (ImportValidationException e) {
            // Если импорт (dryRun = false) провалился с ошибками валидации, возвращаем 422
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(e.getReport());
        }
    }

    @PostMapping("/resources")
    public ResponseEntity<ImportResultDto> importResources(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "delimiter", defaultValue = ",") char delimiter,
            @RequestParam(value = "dryRun", defaultValue = "false") boolean dryRun) {
        try {
            ImportResultDto result = importService.importResources(file, delimiter, dryRun);
            return ResponseEntity.ok(result);
        } catch (ImportValidationException e) {
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(e.getReport());
        }
    }
}