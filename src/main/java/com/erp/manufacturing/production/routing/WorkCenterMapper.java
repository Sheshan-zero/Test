package com.erp.manufacturing.production.routing;

import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class WorkCenterMapper {
    private final ModelMapper modelMapper;

    public WorkCenterDto toDto(WorkCenter entity) {
        return modelMapper.map(entity, WorkCenterDto.class);
    }

    public WorkCenter toEntity(WorkCenterDto dto) {
        return modelMapper.map(dto, WorkCenter.class);
    }

    public Page<WorkCenterDto> toDtoPage(Page<WorkCenter> entities) {
        return entities.map(this::toDto);
    }
    
    public List<WorkCenterDto> toDtoList(List<WorkCenter> entities) {
        return entities.stream().map(this::toDto).collect(Collectors.toList());
    }
}
