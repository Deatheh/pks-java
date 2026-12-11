package petproject.javapks.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import petproject.javapks.dto.export.ExportFormat;
import petproject.javapks.dto.request.resource.CreateResourceRequest;
import petproject.javapks.dto.request.resource.ResourceFilterRequest;
import petproject.javapks.dto.request.resource.UpdateResourceRequest;
import petproject.javapks.dto.response.ExportedFileDto;
import petproject.javapks.dto.response.ImportResultDto;
import petproject.javapks.dto.response.ResourceDto;
import petproject.javapks.service.ExportService;
import petproject.javapks.service.ImportService;
import petproject.javapks.service.ResourceService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/resource")
@RequiredArgsConstructor
public class ResourceController {
    private final ResourceService resourceService;
    private final ImportService importService;
    private final ExportService exportService;

    @PostMapping
    public ResponseEntity<ResourceDto> createResource(
            @Valid @RequestBody CreateResourceRequest dto
    ){
        return ResponseEntity.status(HttpStatus.CREATED).body(resourceService.createResource(dto));
    }

    @GetMapping("/{uuid}")
    public ResponseEntity<ResourceDto> getResourceByUUID(
            @PathVariable UUID uuid
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(resourceService.getResourceByUuid(uuid));
    }

    @GetMapping
    public ResponseEntity<List<ResourceDto>> getResourcesByFilters(
            @ModelAttribute ResourceFilterRequest filter,
            @RequestParam(defaultValue = "0") Long offset,
            @RequestParam(defaultValue = "20") Long count,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(required = false) LocalDateTime afterCreatedAt,
            @RequestParam(required = false) UUID afterUuid
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(resourceService.getResources(
                filter,
                offset,
                count,
                sortBy,
                sortDir,
                afterCreatedAt,
                afterUuid
        ));
    }

    @PutMapping("/{uuid}")
    public ResponseEntity<ResourceDto> updateResource(
            @PathVariable UUID uuid,
            @Valid @RequestBody UpdateResourceRequest dto
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(resourceService.updateResource(uuid, dto));
    }

    @DeleteMapping("/{uuid}")
    public ResponseEntity<Void> deleteResource(
            @PathVariable UUID uuid
    ) {
        resourceService.deleteResource(uuid);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImportResultDto> importResources(
            @RequestPart("file") MultipartFile file,
            @RequestParam(defaultValue = ",") char delimiter,
            @RequestParam(defaultValue = "false") boolean dryRun) {
        return ResponseEntity.ok(importService.importResources(file, delimiter, dryRun));
    }

    private static ResponseEntity<byte[]> fileResponse(ExportedFileDto file) {
        return ResponseEntity.ok()                                                        // 200
                .contentType(MediaType.parseMediaType(file.contentType()))                // text/csv или xlsx-mime
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + file.filename() + "\"")               // «сохранить как users.csv»
                .body(file.bytes());                                                      // сами байты
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportResources(@RequestParam(defaultValue = "CSV") ExportFormat format) {
        return fileResponse(exportService.exportResources(format));
    }
}
