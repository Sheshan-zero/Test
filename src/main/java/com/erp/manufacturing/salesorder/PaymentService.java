package com.erp.manufacturing.salesorder;

import com.erp.manufacturing.accounting.GeneralLedgerService;
import com.erp.manufacturing.common.BusinessException;
import com.erp.manufacturing.common.ResourceNotFoundException;
import com.erp.manufacturing.salesorder.dto.PaymentUpsertRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final SalesOrderRepository salesOrderRepository;
    private final GeneralLedgerService generalLedgerService;

    @Transactional(readOnly = true)
    public Page<Payment> getAll(Pageable pageable) {
        return paymentRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Payment getById(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id: " + id));
    }

    public Payment create(PaymentUpsertRequest request) {
        Payment payment = new Payment();
        apply(payment, request);
        Payment saved = paymentRepository.save(payment);
        if (isCompleted(saved)) postPayment(saved);
        return saved;
    }

    public Payment update(Long id, PaymentUpsertRequest request) {
        Payment payment = getById(id);
        if (isCompleted(payment)) throw new BusinessException("Completed payments are immutable; reverse them instead");
        apply(payment, request);
        Payment saved = paymentRepository.save(payment);
        if (isCompleted(saved)) postPayment(saved);
        return saved;
    }

    public void delete(Long id) {
        Payment payment = getById(id);
        if (isCompleted(payment)) throw new BusinessException("Completed payments cannot be deleted; reverse them instead");
        paymentRepository.delete(payment);
    }

    private void apply(Payment payment, PaymentUpsertRequest request) {
        SalesOrder salesOrder = salesOrderRepository.findById(request.getSalesOrderId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Sales order not found with id: " + request.getSalesOrderId()
                ));
        payment.setSalesOrder(salesOrder);
        payment.setPaymentDate(request.getPaymentDate() == null ? LocalDateTime.now() : request.getPaymentDate());
        payment.setAmount(request.getAmount());
        payment.setPaymentMethod(request.getPaymentMethod());
        payment.setPaymentStatus(
                request.getPaymentStatus() == null || request.getPaymentStatus().isBlank()
                        ? "Pending"
                        : request.getPaymentStatus()
        );
    }

    private boolean isCompleted(Payment payment) {
        return "Completed".equalsIgnoreCase(payment.getPaymentStatus());
    }

    private void postPayment(Payment payment) {
        String method = payment.getPaymentMethod() == null ? "" : payment.getPaymentMethod().toLowerCase();
        String debitCode = method.contains("bank") || method.contains("card") || method.contains("cheque")
                ? GeneralLedgerService.BANK : GeneralLedgerService.CASH;
        String debitName = debitCode.equals(GeneralLedgerService.BANK) ? "Bank" : "Cash";
        generalLedgerService.recordBalancedEntry(debitCode, debitName,
                GeneralLedgerService.ACCOUNTS_RECEIVABLE, "Accounts Receivable", payment.getAmount(),
                "SALESORDER_PAYMENT", payment.getSalesOrder().getSalesOrderId(),
                "Customer payment " + payment.getPaymentId());
    }
}
