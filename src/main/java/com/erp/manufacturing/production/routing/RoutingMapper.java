package com.erp.manufacturing.production.routing;

import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class RoutingMapper {
    private final ModelMapper modelMapper;

    public RoutingDto toDto(Routing entity) {
        return modelMapper.map(entity, RoutingDto.class);
    }

    public Routing toEntity(RoutingDto dto) {
        return modelMapper.map(dto, Routing.class);
    }

    public Page<RoutingDto> toDtoPage(Page<Routing> entities) {
        return entities.map(this::toDto);
    }
    
    public List<RoutingDto> toDtoList(List<Routing> entities) {
        return entities.stream().map(this::toDto).collect(Collectors.toList());
    }
}
