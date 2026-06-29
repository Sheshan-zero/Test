package com.erp.manufacturing.production.routing;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/routings")
@RequiredArgsConstructor
public class RoutingController {

    private final RoutingService routingService;
    private final RoutingMapper routingMapper;

    @GetMapping
    public ResponseEntity<?> getAllRoutings(Pageable pageable, @RequestParam(required = false) Boolean noPage) {
        if (Boolean.TRUE.equals(noPage)) {
            return ResponseEntity.ok(routingMapper.toDtoList(routingService.getAllRoutings()));
        }
        return ResponseEntity.ok(routingMapper.toDtoPage(routingService.getAllRoutings(pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RoutingDto> getRoutingById(@PathVariable Long id) {
        return ResponseEntity.ok(routingMapper.toDto(routingService.getRoutingById(id)));
    }

    @PostMapping
    public ResponseEntity<RoutingDto> createRouting(@RequestBody RoutingDto dto) {
        Routing entity = routingMapper.toEntity(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(routingMapper.toDto(routingService.createRouting(entity)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RoutingDto> updateRouting(@PathVariable Long id, @RequestBody RoutingDto dto) {
        Routing entity = routingMapper.toEntity(dto);
        return ResponseEntity.ok(routingMapper.toDto(routingService.updateRouting(id, entity)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRouting(@PathVariable Long id) {
        routingService.deleteRouting(id);
        return ResponseEntity.noContent().build();
    }
}
