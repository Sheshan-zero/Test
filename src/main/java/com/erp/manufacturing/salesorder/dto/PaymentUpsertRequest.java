package com.erp.manufacturing.salesorder.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class PaymentUpsertRequest {
    private @NotNull Long salesOrderId;
    private LocalDateTime paymentDate;
    private @NotNull @Positive BigDecimal amount;
    private @Size(max = 30) String paymentMethod;
    private @Size(max = 30) String paymentStatus;
}
