package com.erp.manufacturing.production.routing;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/work-centers")
@RequiredArgsConstructor
public class WorkCenterController {

    private final WorkCenterService workCenterService;
    private final WorkCenterMapper workCenterMapper;

    @GetMapping
    public ResponseEntity<?> getAllWorkCenters(Pageable pageable, @RequestParam(required = false) Boolean noPage) {
        if (Boolean.TRUE.equals(noPage)) {
            return ResponseEntity.ok(workCenterMapper.toDtoList(workCenterService.getAllWorkCenters()));
        }
        return ResponseEntity.ok(workCenterMapper.toDtoPage(workCenterService.getAllWorkCenters(pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<WorkCenterDto> getWorkCenterById(@PathVariable Long id) {
        return ResponseEntity.ok(workCenterMapper.toDto(workCenterService.getWorkCenterById(id)));
    }

    @PostMapping
    public ResponseEntity<WorkCenterDto> createWorkCenter(@RequestBody WorkCenterDto dto) {
        WorkCenter entity = workCenterMapper.toEntity(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(workCenterMapper.toDto(workCenterService.createWorkCenter(entity)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<WorkCenterDto> updateWorkCenter(@PathVariable Long id, @RequestBody WorkCenterDto dto) {
        WorkCenter entity = workCenterMapper.toEntity(dto);
        return ResponseEntity.ok(workCenterMapper.toDto(workCenterService.updateWorkCenter(id, entity)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteWorkCenter(@PathVariable Long id) {
        workCenterService.deleteWorkCenter(id);
        return ResponseEntity.noContent().build();
    }
}
