package com.erp.manufacturing.production.routing;

import com.erp.manufacturing.common.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class RoutingService {

    private final RoutingRepository routingRepository;

    @Transactional(readOnly = true)
    public Page<Routing> getAllRoutings(Pageable pageable) {
        return routingRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public List<Routing> getAllRoutings() {
        return routingRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Routing getRoutingById(Long id) {
        return routingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Routing not found"));
    }

    public Routing createRouting(Routing routing) {
        if (routing.getOperations() != null) {
            for (RoutingOperation op : routing.getOperations()) {
                op.setRouting(routing);
            }
        }
        return routingRepository.save(routing);
    }

    public Routing updateRouting(Long id, Routing routing) {
        Routing existing = getRoutingById(id);
        existing.setFinishedProductItemId(routing.getFinishedProductItemId());
        existing.setName(routing.getName());
        existing.setVersion(routing.getVersion());

        if (routing.getOperations() != null) {
            List<RoutingOperation> incomingOps = routing.getOperations();
            Map<Long, RoutingOperation> existingById = existing.getOperations().stream()
                    .filter(o -> o.getOperationId() != null)
                    .collect(Collectors.toMap(RoutingOperation::getOperationId, Function.identity()));

            existing.getOperations().removeIf(o -> o.getOperationId() != null &&
                    incomingOps.stream().noneMatch(io -> o.getOperationId().equals(io.getOperationId())));

            for (RoutingOperation incoming : incomingOps) {
                RoutingOperation target;
                if (incoming.getOperationId() == null) {
                    target = new RoutingOperation();
                    target.setRouting(existing);
                    existing.getOperations().add(target);
                } else {
                    target = existingById.get(incoming.getOperationId());
                }
                if (target != null) {
                    target.setWorkCenterId(incoming.getWorkCenterId());
                    target.setSequenceNumber(incoming.getSequenceNumber());
                    target.setOperationName(incoming.getOperationName());
                    target.setSetupTimeMinutes(incoming.getSetupTimeMinutes());
                    target.setRunTimeMinutes(incoming.getRunTimeMinutes());
                }
            }
        } else {
            if (existing.getOperations() != null) {
                existing.getOperations().clear();
            }
        }
        return routingRepository.save(existing);
    }

    public void deleteRouting(Long id) {
        routingRepository.deleteById(id);
    }
}
