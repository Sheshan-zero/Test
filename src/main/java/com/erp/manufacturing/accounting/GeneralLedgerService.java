package com.erp.manufacturing.accounting;

import com.erp.manufacturing.common.BusinessException;
import com.erp.manufacturing.common.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class GeneralLedgerService {
    public static final String CASH = "1000";
    public static final String BANK = "1010";
    public static final String ACCOUNTS_RECEIVABLE = "1100";
    public static final String INVENTORY = "1200";
    public static final String WORK_IN_PROGRESS = "1210";
    public static final String ACCOUNTS_PAYABLE = "2000";
    public static final String PAYROLL_PAYABLE = "2100";
    public static final String SALES_REVENUE = "4000";
    public static final String COST_OF_GOODS_SOLD = "5000";
    public static final String PAYROLL_EXPENSE = "6100";

    private final GeneralLedgerEntryRepository generalLedgerEntryRepository;
    private final JdbcTemplate jdbcTemplate;

    @Transactional(readOnly = true)
    public Page<GeneralLedgerEntry> getAllEntries(Pageable pageable) {
        return generalLedgerEntryRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public GeneralLedgerEntry getEntryById(Long id) {
        return generalLedgerEntryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ledger entry not found with id: " + id));
    }

    public GeneralLedgerEntry createEntry(GeneralLedgerEntry ignored) {
        throw new BusinessException("Individual ledger lines are disabled; post a balanced journal through /api/accounting/journals");
    }

    public List<GeneralLedgerEntry> recordBalancedEntry(String debitCode, String debitName,
            String creditCode, String creditName, BigDecimal amount, String sourceType,
            Long sourceId, String description) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Ledger amount must be greater than 0");
        }
        return recordJournal(sourceType, sourceId, description, List.of(
                new JournalLine(debitCode, debitName, amount, BigDecimal.ZERO),
                new JournalLine(creditCode, creditName, BigDecimal.ZERO, amount)));
    }

    public List<GeneralLedgerEntry> recordJournal(String sourceType, Long sourceId,
            String description, List<JournalLine> lines) {
        if (lines == null || lines.size() < 2) throw new BusinessException("A journal requires at least two lines");
        BigDecimal debits = lines.stream().map(l -> value(l.debitAmount())).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal credits = lines.stream().map(l -> value(l.creditAmount())).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (debits.compareTo(BigDecimal.ZERO) <= 0 || debits.compareTo(credits) != 0) {
            throw new BusinessException("Journal debits and credits must be positive and equal");
        }

        LocalDateTime now = LocalDateTime.now();
        assertOpenPeriod(now);
        Long journalId = jdbcTemplate.queryForObject("SELECT accounting_journal_seq.NEXTVAL FROM dual", Long.class);
        jdbcTemplate.update("INSERT INTO accounting_journal (journal_id, journal_date, description, source_type, source_id, status) VALUES (?, ?, ?, ?, ?, 'POSTED')",
                journalId, now, description, sourceType, sourceId);

        List<GeneralLedgerEntry> entries = lines.stream().map(line -> {
            String accountName = activeAccountName(line.accountCode());
            GeneralLedgerEntry entry = GeneralLedgerEntry.builder()
                    .journalId(journalId).accountCode(line.accountCode()).accountName(accountName)
                    .debitAmount(value(line.debitAmount())).creditAmount(value(line.creditAmount()))
                    .entryDate(now).sourceTable(sourceType).sourceId(sourceId).description(description).build();
            validateLine(entry);
            return entry;
        }).toList();
        return generalLedgerEntryRepository.saveAll(entries);
    }

    public List<GeneralLedgerEntry> reverseJournal(Long journalId, String reason) {
        List<GeneralLedgerEntry> original = generalLedgerEntryRepository.findAll().stream()
                .filter(line -> journalId.equals(line.getJournalId())).toList();
        if (original.isEmpty()) throw new ResourceNotFoundException("Journal not found with id: " + journalId);
        Integer reversed = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM accounting_journal WHERE reversal_of_journal_id = ?", Integer.class, journalId);
        if (reversed != null && reversed > 0) throw new BusinessException("Journal is already reversed");
        List<JournalLine> lines = original.stream().map(line -> new JournalLine(line.getAccountCode(),
                line.getAccountName(), line.getCreditAmount(), line.getDebitAmount())).toList();
        List<GeneralLedgerEntry> reversal = recordJournal("JOURNAL_REVERSAL", journalId, reason, lines);
        jdbcTemplate.update("UPDATE accounting_journal SET reversal_of_journal_id = ? WHERE journal_id = ?",
                journalId, reversal.get(0).getJournalId());
        jdbcTemplate.update("UPDATE accounting_journal SET status = 'REVERSED' WHERE journal_id = ?", journalId);
        return reversal;
    }

    private void assertOpenPeriod(LocalDateTime date) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM accounting_period WHERE ? BETWEEN start_date AND end_date AND status = 'OPEN'",
                Integer.class, Date.valueOf(date.toLocalDate()));
        if (count == null || count == 0) throw new BusinessException("No open accounting period for " + date.toLocalDate());
    }

    private String activeAccountName(String code) {
        List<String> names = jdbcTemplate.queryForList(
                "SELECT account_name FROM chart_of_account WHERE account_code = ? AND active = 1", String.class, code);
        if (names.isEmpty()) throw new BusinessException("Unknown or inactive account: " + code);
        return names.get(0);
    }

    private void validateLine(GeneralLedgerEntry entry) {
        BigDecimal debit = value(entry.getDebitAmount());
        BigDecimal credit = value(entry.getCreditAmount());
        if ((debit.signum() > 0) == (credit.signum() > 0)) {
            throw new BusinessException("Each journal line must contain exactly one positive debit or credit");
        }
    }

    private BigDecimal value(BigDecimal amount) { return amount == null ? BigDecimal.ZERO : amount; }

    public record JournalLine(String accountCode, String accountName,
                              BigDecimal debitAmount, BigDecimal creditAmount) {}
}
