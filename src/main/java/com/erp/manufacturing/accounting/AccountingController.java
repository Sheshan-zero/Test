package com.erp.manufacturing.accounting;

import com.erp.manufacturing.common.BusinessException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/accounting")
@RequiredArgsConstructor
public class AccountingController {
    private final GeneralLedgerService ledgerService;
    private final JdbcTemplate jdbcTemplate;

    @GetMapping("/accounts")
    public List<Map<String, Object>> accounts() {
        return jdbcTemplate.queryForList("SELECT account_code, account_name, account_type, normal_balance, active FROM chart_of_account ORDER BY account_code");
    }

    @PostMapping("/accounts")
    @ResponseStatus(HttpStatus.CREATED)
    public void createAccount(@Valid @RequestBody AccountRequest request) {
        String type = request.accountType().toUpperCase();
        String normal = request.normalBalance().toUpperCase();
        if (!List.of("ASSET", "LIABILITY", "EQUITY", "REVENUE", "EXPENSE").contains(type))
            throw new BusinessException("Invalid account type");
        if (!List.of("DEBIT", "CREDIT").contains(normal)) throw new BusinessException("Invalid normal balance");
        jdbcTemplate.update("INSERT INTO chart_of_account (account_code, account_name, account_type, normal_balance, active) VALUES (?, ?, ?, ?, 1)",
                request.accountCode(), request.accountName(), type, normal);
    }

    @GetMapping("/periods")
    public List<Map<String, Object>> periods() {
        return jdbcTemplate.queryForList("SELECT period_id, period_name, start_date, end_date, status FROM accounting_period ORDER BY start_date DESC");
    }

    @PostMapping("/periods")
    @ResponseStatus(HttpStatus.CREATED)
    public void createPeriod(@Valid @RequestBody PeriodRequest request) {
        if (request.endDate().isBefore(request.startDate())) throw new BusinessException("Period end date cannot precede start date");
        jdbcTemplate.update("INSERT INTO accounting_period (period_id, period_name, start_date, end_date, status) VALUES (accounting_period_seq.NEXTVAL, ?, ?, ?, 'OPEN')",
                request.name(), Date.valueOf(request.startDate()), Date.valueOf(request.endDate()));
    }

    @PostMapping("/periods/{id}/close")
    public void closePeriod(@PathVariable Long id) {
        if (jdbcTemplate.update("UPDATE accounting_period SET status = 'CLOSED' WHERE period_id = ? AND status = 'OPEN'", id) == 0)
            throw new BusinessException("Open accounting period not found");
    }

    @PostMapping("/journals")
    @ResponseStatus(HttpStatus.CREATED)
    public List<GeneralLedgerEntry> postJournal(@Valid @RequestBody JournalRequest request) {
        return ledgerService.recordJournal("MANUAL_JOURNAL", null, request.description(), request.lines().stream()
                .map(line -> new GeneralLedgerService.JournalLine(line.accountCode(), line.accountName(), line.debit(), line.credit())).toList());
    }

    @PostMapping("/journals/{id}/reverse")
    public List<GeneralLedgerEntry> reverse(@PathVariable Long id, @RequestBody ReversalRequest request) {
        return ledgerService.reverseJournal(id, request.reason());
    }

    @PostMapping("/payroll")
    @ResponseStatus(HttpStatus.CREATED)
    public List<GeneralLedgerEntry> postPayroll(@Valid @RequestBody PayrollRequest request) {
        return ledgerService.recordBalancedEntry(GeneralLedgerService.PAYROLL_EXPENSE, "Payroll Expense",
                GeneralLedgerService.PAYROLL_PAYABLE, "Payroll Payable", request.amount(), "PAYROLL",
                request.employeeId(), request.description());
    }

    @GetMapping("/reports/trial-balance")
    public List<Map<String, Object>> trialBalance(@RequestParam LocalDate from, @RequestParam LocalDate to) {
        return balances(from, to, null);
    }

    @GetMapping("/reports/profit-and-loss")
    public List<Map<String, Object>> profitAndLoss(@RequestParam LocalDate from, @RequestParam LocalDate to) {
        return balances(from, to, "AND coa.account_type IN ('REVENUE','EXPENSE')");
    }

    @GetMapping("/reports/balance-sheet")
    public List<Map<String, Object>> balanceSheet(@RequestParam LocalDate asOf) {
        return balances(LocalDate.of(1900, 1, 1), asOf, "AND coa.account_type IN ('ASSET','LIABILITY','EQUITY')");
    }

    @GetMapping("/receivables")
    public List<Map<String, Object>> receivables() {
        return subledger("1100", "SALESORDER");
    }

    @GetMapping("/payables")
    public List<Map<String, Object>> payables() {
        return subledger("2000", "PURCHASEORDER");
    }

    @GetMapping("/reports/tax-summary")
    public List<Map<String, Object>> taxSummary(@RequestParam LocalDate from, @RequestParam LocalDate to) {
        return jdbcTemplate.queryForList("SELECT account_code, account_name, SUM(debit_amount) debits, SUM(credit_amount) credits FROM generalledgerentry WHERE account_code IN ('1300','2200') AND entry_date >= ? AND entry_date < ? GROUP BY account_code, account_name ORDER BY account_code",
                Date.valueOf(from), Date.valueOf(to.plusDays(1)));
    }

    @PostMapping("/bank-transactions")
    @ResponseStatus(HttpStatus.CREATED)
    public void addBankTransaction(@Valid @RequestBody BankTransactionRequest request) {
        jdbcTemplate.update("INSERT INTO accounting_bank_transaction (bank_transaction_id, transaction_date, reference, amount, description, reconciled) VALUES (accounting_bank_tx_seq.NEXTVAL, ?, ?, ?, ?, 0)",
                Date.valueOf(request.date()), request.reference(), request.amount(), request.description());
    }

    @PostMapping("/bank-transactions/{id}/reconcile/{ledgerEntryId}")
    public void reconcile(@PathVariable Long id, @PathVariable Long ledgerEntryId) {
        Integer matches = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM generalledgerentry WHERE ledger_entry_id = ? AND account_code IN ('1000','1010')", Integer.class, ledgerEntryId);
        if (matches == null || matches == 0) throw new BusinessException("Ledger entry is not a cash or bank entry");
        if (jdbcTemplate.update("UPDATE accounting_bank_transaction SET reconciled = 1, ledger_entry_id = ? WHERE bank_transaction_id = ? AND reconciled = 0", ledgerEntryId, id) == 0)
            throw new BusinessException("Unreconciled bank transaction not found");
    }

    @GetMapping("/bank-reconciliation")
    public List<Map<String, Object>> bankReconciliation() {
        return jdbcTemplate.queryForList("SELECT bank_transaction_id, transaction_date, reference, amount, description, reconciled, ledger_entry_id FROM accounting_bank_transaction ORDER BY transaction_date DESC");
    }

    private List<Map<String, Object>> balances(LocalDate from, LocalDate to, String typeFilter) {
        String filter = typeFilter == null ? "" : typeFilter;
        return jdbcTemplate.queryForList("SELECT coa.account_code, coa.account_name, coa.account_type, COALESCE(SUM(gl.debit_amount),0) debits, COALESCE(SUM(gl.credit_amount),0) credits, COALESCE(SUM(gl.debit_amount-gl.credit_amount),0) balance FROM chart_of_account coa LEFT JOIN generalledgerentry gl ON gl.account_code=coa.account_code AND gl.entry_date >= ? AND gl.entry_date < ? WHERE 1=1 " + filter + " GROUP BY coa.account_code, coa.account_name, coa.account_type ORDER BY coa.account_code",
                Date.valueOf(from), Date.valueOf(to.plusDays(1)));
    }

    private List<Map<String, Object>> subledger(String accountCode, String sourceType) {
        return jdbcTemplate.queryForList("SELECT source_id, SUM(debit_amount-credit_amount) balance FROM generalledgerentry WHERE account_code = ? GROUP BY source_id HAVING SUM(debit_amount-credit_amount) <> 0 ORDER BY source_id", accountCode);
    }

    public record AccountRequest(@NotBlank String accountCode, @NotBlank String accountName,
            @NotBlank String accountType, @NotBlank String normalBalance) {}
    public record PeriodRequest(@NotBlank String name, @NotNull LocalDate startDate, @NotNull LocalDate endDate) {}
    public record JournalLineRequest(@NotBlank String accountCode, @NotBlank String accountName, BigDecimal debit, BigDecimal credit) {}
    public record JournalRequest(@NotBlank String description, @NotEmpty List<@Valid JournalLineRequest> lines) {}
    public record ReversalRequest(@NotBlank String reason) {}
    public record PayrollRequest(@NotNull Long employeeId, @NotNull @Positive BigDecimal amount, @NotBlank String description) {}
    public record BankTransactionRequest(@NotNull LocalDate date, @NotBlank String reference, @NotNull BigDecimal amount, String description) {}
}
