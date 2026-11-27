package com.gsl.rules.edit.finance;

import com.gsl.database.dao.adm.AdmYearDao;
import com.gsl.database.dao.finance.FinVchDetDao;
import com.gsl.enums.CashBankType;
import com.gsl.enums.PeriodDomain;
import com.gsl.enums.VoucherDomain;
import com.gsl.model.adm.AdmYear;
import com.gsl.model.finance.FinVchDet;
import com.gsl.model.finance.FinVchMain;
import com.gsl.utils.Log;
import com.gsl.utils.dataprovider.source.finance.common.AccountingPeriodCache;
import com.gsl.utils.dataprovider.source.finance.common.AccountingPeriodResolver;
import org.jdbi.v3.core.Jdbi;

import java.time.LocalDate;
import java.util.List;

/**
 * Builds {@link VoucherEditFacts} for one claimed or candidate voucher with read-only queries: header, Cash/Bank GL (type and bank-integration
 * columns), BRS flag, latest instrument date and accounting-period state. Reuses {@link AccountingPeriodCache} so scanning many candidates
 * does not repeat the period lookups.
 */
public final class VoucherEditFactsReader {

    private VoucherEditFactsReader() {}

    /** The bank-integration columns of the voucher's Cash/Bank GL. */
    private record GlFacts(String srctype, String bankIntgStatus, LocalDate activatedOn, LocalDate deactivatedOn) {}

    public static VoucherEditFacts read(Jdbi jdbi, VoucherDomain domain, FinVchMain header, AccountingPeriodCache cache, PeriodDomain period) {
        GlFacts gl = jdbi.withHandle(h -> h.createQuery(
                        "SELECT srctype, bank_intg_status, bank_intg_activated_on, bank_intg_deactivated_on FROM fingl WHERE glcode = :glcode")
                .bind("glcode", header.getGlcode())
                .map((rs, ctx) -> new GlFacts(
                        rs.getString("srctype"),
                        rs.getString("bank_intg_status"),
                        rs.getTimestamp("bank_intg_activated_on") == null ? null : rs.getTimestamp("bank_intg_activated_on").toLocalDateTime().toLocalDate(),
                        rs.getTimestamp("bank_intg_deactivated_on") == null ? null : rs.getTimestamp("bank_intg_deactivated_on").toLocalDateTime().toLocalDate()))
                .findFirst().orElse(null));

        boolean brsDone = jdbi.withHandle(h -> h.createQuery(
                        "SELECT EXISTS (SELECT 1 FROM finvchdet WHERE vchcode = :vchcode AND brsdt IS NOT NULL)")
                .bind("vchcode", header.getVchcode()).mapTo(Boolean.class).one());

        List<FinVchDet> lines = jdbi.onDemand(FinVchDetDao.class).findByVoucherCode(header.getVchcode());
        LocalDate instrumentDate = lines.stream()
                .filter(l -> l.getChqno() != null && l.getChqdt() != null)
                .map(l -> l.getChqdt().toLocalDate())
                .max(LocalDate::compareTo).orElse(null);

        AdmYear year = jdbi.onDemand(AdmYearDao.class).findByYcode(header.getYcode()).orElse(null);
        boolean periodOpen = cache != null ? cache.isEditable(jdbi, header, period)
                : AccountingPeriodResolver.isEditable(jdbi, header, period);

        LocalDate voucherDate = header.getVchdt();
        return VoucherEditFacts.builder()
                .domain(domain)
                .vchcode(header.getVchcode())
                .releaseStatus(header.getReleaseStatus())
                .voucherDate(voucherDate)
                .cashBank(gl == null ? null : CashBankType.fromSrctype(gl.srctype()))
                .brsDone(brsDone)
                .bankIntegrated(gl != null && isBankIntegrated(gl, voucherDate))
                .instrumentDate(instrumentDate)
                .periodOpen(periodOpen)
                .yearFirstDay(year == null ? null : AccountingPeriodResolver.firstValidDay(year))
                .yearLastDay(year == null ? null : AccountingPeriodResolver.lastValidDay(year))
                .today(LocalDate.now())
                .pdcAllowed(null)
                .build();
    }

    /**
     * Integration is active when {@code bank_intg_status} is set and the voucher date lies inside [activated_on, deactivated_on]
     * (open-ended when a bound is null). The exact status value that means "active" has not been observed: every fingl row on clone-staging has
     * a NULL status (probe 2026-11-27), so any non-blank status is read as active until a real value is seen.
     */
    static boolean isBankIntegrated(GlFacts gl, LocalDate voucherDate) {
        if (gl.bankIntgStatus() == null || gl.bankIntgStatus().isBlank()) return false;
        if (voucherDate == null) return true;
        boolean afterStart = gl.activatedOn() == null || !voucherDate.isBefore(gl.activatedOn());
        boolean beforeEnd = gl.deactivatedOn() == null || !voucherDate.isAfter(gl.deactivatedOn());
        return afterStart && beforeEnd;
    }

    /** Test seam for {@link #isBankIntegrated(GlFacts, LocalDate)}. */
    public static boolean bankIntegrated(String status, LocalDate activatedOn, LocalDate deactivatedOn, LocalDate voucherDate) {
        return isBankIntegrated(new GlFacts("B", status, activatedOn, deactivatedOn), voucherDate);
    }
}
