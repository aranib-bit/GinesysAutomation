package com.gsl.database.query;

import com.gsl.database.DatabaseManager;
import com.gsl.database.DbAvailability;
import com.gsl.utils.list.ListQuerySpec;
import org.jdbi.v3.core.statement.Query;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Expected data for a Finance voucher LIST screen, computed the way the list API does (Finance
 * list-view QA reference §3/§11): rows of the module's {@code NRV_VOUCHER_*_LIST} read-model view,
 * INNER JOINed to {@code HRDEMP_OU} on the owner site and limited to the connected OU and user,
 * then the dynamic filter, the sort and a Skip/Take window, plus a separate COUNT of the same
 * filtered query.
 *
 * <p>The list DTO property names the UI/API use ({@code VoucherNumber}, {@code OwnerSite}, ...)
 * map to the view's columns by lower-casing — validated against the live view. Every identifier
 * reaching SQL is checked against {@link #IDENT}; every value is bound, never concatenated.
 */
public final class FinVoucherListQuery {

    private static final Pattern IDENT = Pattern.compile("[a-z][a-z0-9_]*");

    /** A page of expected rows plus the total of the filtered query and the SQL that produced them. */
    public record Result(long total, List<Map<String, Object>> rows, String sql) { }

    private FinVoucherListQuery() {
    }

    /** {@code hrdemp.code} of a login name ({@code hrdemp.eno}), or {@code null} when no such employee exists. */
    public static Long hrdempCodeOf(String loginName) {
        DbAvailability.requireAvailable("list expected-data (hrdemp lookup)");
        return DatabaseManager.getJdbi().withHandle(h -> h
                .createQuery("SELECT ecode FROM hrdemp WHERE lower(eno::text) = lower(:login) LIMIT 1")
                .bind("login", loginName).mapTo(Long.class).findFirst().orElse(null));
    }

    /** OU codes the employee has any site allocation in ({@code hrdemp_ou}) — the candidates for the connected OU. */
    public static List<Long> allocatedOus(long hrdempCode) {
        DbAvailability.requireAvailable("list expected-data (hrdemp_ou lookup)");
        return DatabaseManager.getJdbi().withHandle(h -> h
                .createQuery("SELECT DISTINCT admou_code FROM hrdemp_ou WHERE hrdemp_code = :u AND admou_code IS NOT NULL ORDER BY 1")
                .bind("u", hrdempCode).mapTo(Long.class).list());
    }

    /** Rows of {@code view} visible to the user in {@code ouCode} and matching {@code spec}; {@code limit <= 0} reads every row. */
    public static Result fetch(String view, long hrdempCode, long ouCode, ListQuerySpec spec,
                               int offset, int limit) {
        DbAvailability.requireAvailable("list expected-data (" + view + ")");
        String from = fromClause(view);
        List<Object> binds = new ArrayList<>();
        String where = whereClause(spec, binds);
        String order = orderClause(spec);
        String page = limit > 0 ? " OFFSET " + Math.max(0, offset) + " ROWS FETCH NEXT " + limit + " ROWS ONLY" : "";
        String selectSql = "SELECT v.* " + from + where + order + page;
        String countSql = "SELECT COUNT(*) " + from + where;

        return DatabaseManager.getJdbi().withHandle(h -> {
            long total = bind(h.createQuery(countSql), hrdempCode, ouCode, binds).mapTo(Long.class).one();
            List<Map<String, Object>> rows = bind(h.createQuery(selectSql), hrdempCode, ouCode, binds).mapToMap().list();
            return new Result(total, rows, selectSql + "   /* :user=" + hrdempCode + " :ou=" + ouCode + " binds=" + binds + " */");
        });
    }

    /** Up to {@code n} distinct non-blank values of {@code property} in the user's scope, rarest first — real data to filter on. */
    public static List<String> sampleValues(String view, long hrdempCode, long ouCode, String property, int n) {
        DbAvailability.requireAvailable("list expected-data (sample values of " + property + ")");
        String col = column(property);
        String sql = "SELECT v." + col + "::text " + fromClause(view)
                + " AND v." + col + " IS NOT NULL AND trim(v." + col + "::text) <> '' "
                + "GROUP BY v." + col + "::text ORDER BY count(*) ASC, 1 LIMIT " + Math.max(1, n);
        return DatabaseManager.getJdbi().withHandle(h -> h.createQuery(sql)
                .bind("user", hrdempCode).bind("ou", ouCode).mapTo(String.class).list());
    }

    /** One saved sorter of a grid: the list property and its direction ({@code ASC}/{@code DESC}). */
    public record SavedSort(String property, String direction) { }

    private static final Pattern SAVED_SORTER = Pattern.compile("property=s:([A-Za-z0-9_]+)\\^direction=s:(ASC|DESC)");

    /**
     * The sort order saved for a user's grid ({@code gridstate}: {@code userid}, {@code statekey} = the screen's
     * key, {@code statevalue} = the nested-URL-encoded ExtJS state). Returns {@code null} when the user has no
     * saved row for that key, otherwise the sorters in priority order (possibly empty). The latest row wins.
     */
    public static List<SavedSort> gridStateSorters(long userCode, String stateKey) {
        DbAvailability.requireAvailable("grid state (" + stateKey + ")");
        String raw = DatabaseManager.getJdbi().withHandle(h -> h
                .createQuery("SELECT statevalue FROM gridstate WHERE userid = :u AND statekey = :k ORDER BY id DESC LIMIT 1")
                .bind("u", userCode).bind("k", stateKey).mapTo(String.class).findFirst().orElse(null));
        if (raw == null) return null;
        String decoded = raw, previous;
        do {
            previous = decoded;
            decoded = java.net.URLDecoder.decode(decoded, java.nio.charset.StandardCharsets.UTF_8);
        } while (!decoded.equals(previous));
        int at = decoded.indexOf("sorters=");
        List<SavedSort> sorts = new ArrayList<>();
        if (at >= 0) {
            Matcher m = SAVED_SORTER.matcher(decoded.substring(at));
            while (m.find()) sorts.add(new SavedSort(m.group(1), m.group(2)));
        }
        return sorts;
    }

    /** The largest (latest, for dates) non-blank value of {@code property} in the user scope, as text, or {@code null}. */
    public static String maxValue(String view, long hrdempCode, long ouCode, String property) {
        DbAvailability.requireAvailable("list expected-data (max of " + property + ")");
        String col = column(property);
        String sql = "SELECT max(v." + col + "::text) " + fromClause(view) + " AND v." + col + " IS NOT NULL AND trim(v." + col + "::text) <> ''";
        return DatabaseManager.getJdbi().withHandle(h -> h.createQuery(sql)
                .bind("user", hrdempCode).bind("ou", ouCode).mapTo(String.class).findFirst().orElse(null));
    }

    /** Row count of {@code view} for the user in {@code ouCode} with no criteria — used to find which OU the UI is connected to. */
    public static long count(String view, long hrdempCode, long ouCode) {
        return fetch(view, hrdempCode, ouCode, ListQuerySpec.create(), 0, 1).total();
    }

    private static String fromClause(String view) {
        String v = view.toLowerCase();
        if (!IDENT.matcher(v).matches()) throw new IllegalArgumentException("Bad view name: " + view);
        return "FROM " + v + " v INNER JOIN hrdemp_ou h ON v.admsite_code_owner = h.admsite_code "
                + "WHERE h.admou_code = :ou AND h.hrdemp_code = :user";
    }

    private static String whereClause(ListQuerySpec spec, List<Object> binds) {
        StringBuilder sb = new StringBuilder();
        for (ListQuerySpec.Criterion c : spec.criteria()) {
            String bind = "p" + binds.size();
            sb.append(" AND ").append(c.op().predicate(column(c.property()), bind));
            binds.add(c.op().bindValue(c.value()));
        }
        return sb.toString();
    }

    private static String orderClause(ListQuerySpec spec) {
        if (spec.sort().isEmpty()) return "";
        StringBuilder sb = new StringBuilder(" ORDER BY ");
        for (int i = 0; i < spec.sort().size(); i++) {
            ListQuerySpec.SortKey k = spec.sort().get(i);
            if (i > 0) sb.append(", ");
            sb.append("v.").append(column(k.property())).append(k.ascending() ? " ASC" : " DESC");
        }
        return sb.toString();
    }

    private static String column(String property) {
        String col = property.toLowerCase();
        if (!IDENT.matcher(col).matches()) throw new IllegalArgumentException("Bad list property: " + property);
        return col;
    }

    private static Query bind(Query q, long user, long ou, List<Object> binds) {
        q.bind("user", user).bind("ou", ou);
        for (int i = 0; i < binds.size(); i++) q.bind("p" + i, binds.get(i));
        return q;
    }

    /** Lower-cases keys so callers can look rows up by DTO property name regardless of driver casing. */
    public static Map<String, Object> lower(Map<String, Object> row) {
        Map<String, Object> out = new LinkedHashMap<>();
        row.forEach((k, v) -> out.put(k.toLowerCase(), v));
        return out;
    }
}
