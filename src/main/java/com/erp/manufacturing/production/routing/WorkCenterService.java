package com.erp.manufacturing.production.routing;

import com.erp.manufacturing.common.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class WorkCenterService {

    private final WorkCenterRepository workCenterRepository;

    @Transactional(readOnly = true)
    public Page<WorkCenter> getAllWorkCenters(Pageable pageable) {
        return workCenterRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public List<WorkCenter> getAllWorkCenters() {
        return workCenterRepository.findAll();
    }

    @Transactional(readOnly = true)
    public WorkCenter getWorkCenterById(Long id) {
        return workCenterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Work center not found"));
    }

    public WorkCenter createWorkCenter(WorkCenter workCenter) {
        return workCenterRepository.save(workCenter);
    }

    public WorkCenter updateWorkCenter(Long id, WorkCenter workCenter) {
        WorkCenter existing = getWorkCenterById(id);
        existing.setName(workCenter.getName());
        existing.setCostPerHour(workCenter.getCostPerHour());
        existing.setCapacityHoursPerDay(workCenter.getCapacityHoursPerDay());
        existing.setStatus(workCenter.getStatus());
        return workCenterRepository.save(existing);
    }

    public void deleteWorkCenter(Long id) {
        workCenterRepository.deleteById(id);
    }
}
