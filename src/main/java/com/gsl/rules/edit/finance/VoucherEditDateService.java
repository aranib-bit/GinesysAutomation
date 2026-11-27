package com.gsl.rules.edit.finance;

import com.gsl.database.dao.adm.AdmYearDao;
import com.gsl.enums.PeriodDomain;
import com.gsl.model.adm.AdmYear;
import com.gsl.model.finance.FinVchMain;
import com.gsl.rules.edit.EditAction;
import com.gsl.rules.edit.EditRuleSet;
import com.gsl.utils.dataprovider.fixture.finance.VoucherEditDateVariant;
import com.gsl.utils.dataprovider.source.finance.common.AccountingPeriodResolver;
import org.jdbi.v3.core.Jdbi;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Chooses the new header date for a date-changing Edit scenario so that the {@link VoucherEditRules} accept it - or says that no valid date
 * exists for this voucher. Replaces the date choice that ignored the voucher's own instrument date and, after 60 failed attempts, silently
 * returned a date in a closed month (AccountingPeriodResolver#randomOpenDate).
 *
 * <p>The deliberately invalid variants (CROSS_YEAR_INVALID, FUTURE_DATE on a Cash ledger) keep their intent: they return the date that
 * VIOLATES the named rule, and the rule set is asked for the expected rejection ({@link #expected}).
 */
public final class VoucherEditDateService {

    private static final int MAX_ATTEMPTS = 60;

    private VoucherEditDateService() {}

    /**
     * @return the date to use, or empty when this voucher cannot take a date of that variant (instrument date later than every date the
     *         variant can produce, no open month in range, ...) - the caller skips the candidate with a reason.
     */
    public static Optional<LocalDate> resolve(Jdbi jdbi, FinVchMain header, VoucherEditFacts facts, VoucherEditDateVariant variant,
                                              PeriodDomain domain) {
        AdmYear year = jdbi.onDemand(AdmYearDao.class).findByYcode(header.getYcode())
                .orElseThrow(() -> new IllegalStateException("[VoucherEditDateService] admyear has no row for ycode=" + header.getYcode()));
        long ouCode = AccountingPeriodResolver.resolveOuCode(jdbi, header.getAdmsiteCodeOwner());
        LocalDate first = AccountingPeriodResolver.firstValidDay(year);
        LocalDate last = AccountingPeriodResolver.lastValidDay(year);
        LocalDate today = facts.getToday() == null ? LocalDate.now() : facts.getToday();
        LocalDate floor = facts.getInstrumentDate();

        return switch (variant) {
            case FIRST_DAY -> accept(jdbi, year, ouCode, domain, first, floor);
            case LAST_DAY -> accept(jdbi, year, ouCode, domain, last, floor);
            case RANDOM_MID -> randomOpen(jdbi, year, ouCode, domain, max(first.plusDays(1), floor), min(last, today).minusDays(1));
            // Deterministically just outside the year: the negative case, no floor and no open-month check by design.
            case CROSS_YEAR_INVALID -> Optional.of(last.plusDays(1));
            case FUTURE_DATE -> randomOpen(jdbi, year, ouCode, domain, max(today.plusDays(1), floor), last);
        };
    }

    /** What the application is expected to do with {@code newDate}: empty = accepted, otherwise the blocking verdict (code + message). */
    public static Optional<com.gsl.rules.edit.Verdict> expected(EditRuleSet<VoucherEditFacts, EditProposal> rules, VoucherEditFacts facts,
                                                                LocalDate newDate) {
        return rules.firstBlock(EditAction.CHANGE_DATE, facts, EditProposal.date(newDate));
    }

    private static Optional<LocalDate> accept(Jdbi jdbi, AdmYear year, long ouCode, PeriodDomain domain, LocalDate date, LocalDate floor) {
        if (floor != null && date.isBefore(floor)) return Optional.empty();
        return AccountingPeriodResolver.isMonthOpen(jdbi, date, year.getYcode(), ouCode, domain) ? Optional.of(date) : Optional.empty();
    }

    private static Optional<LocalDate> randomOpen(Jdbi jdbi, AdmYear year, long ouCode, PeriodDomain domain, LocalDate lower, LocalDate upper) {
        if (upper.isBefore(lower)) return Optional.empty();
        long spanDays = ChronoUnit.DAYS.between(lower, upper);
        int attempts = (int) Math.min(spanDays + 1, MAX_ATTEMPTS);
        for (int i = 0; i < attempts; i++) {
            LocalDate candidate = lower.plusDays(ThreadLocalRandom.current().nextLong(spanDays + 1));
            if (AccountingPeriodResolver.isMonthOpen(jdbi, candidate, year.getYcode(), ouCode, domain)) return Optional.of(candidate);
        }
        return Optional.empty();
    }

    private static LocalDate max(LocalDate a, LocalDate b) {
        return b == null || a.isAfter(b) ? a : b;
    }

    private static LocalDate min(LocalDate a, LocalDate b) {
        return a.isBefore(b) ? a : b;
    }
}
