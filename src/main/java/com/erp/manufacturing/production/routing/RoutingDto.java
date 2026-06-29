package com.erp.manufacturing.production.routing;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RoutingDto {
    private Long routingId;
    private Long finishedProductItemId;
    private String name;
    private String version;
    private List<RoutingOperationDto> operations;
}
