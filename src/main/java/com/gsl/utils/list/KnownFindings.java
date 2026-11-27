package com.gsl.utils.list;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.TreeSet;

/**
 * Known application findings, kept as data: each id has a {@code match} (text the failure message contains), an
 * optional {@code columns} list (the message must also name one of them in brackets, e.g. {@code [BRS Date]}) and a
 * {@code note}. A failure that matches is reported as a KNOWN FINDING instead of failing the test; anything else is new.
 *
 * <pre>
 * SAVED_SORT_LAG.match=Saved grid state differs from the grid
 * SAVED_SORT_LAG.note=gridstate keeps the sort order from before the last multi-sort
 * DATE_FILTER_ON_TEXT_COLUMN.match=APP_ERROR_DIALOG
 * DATE_FILTER_ON_TEXT_COLUMN.columns=Instrument Date,BRS Date
 * </pre>
 */
public final class KnownFindings {

    /** One catalogued finding. */
    public record Finding(String id, String match, List<String> columns, String note) { }

    private final List<Finding> findings = new ArrayList<>();

    private KnownFindings(Properties source) {
        for (String key : new TreeSet<>(source.stringPropertyNames())) {
            if (!key.endsWith(".match")) {
                continue;
            }
            String id = key.substring(0, key.length() - ".match".length());
            String columns = source.getProperty(id + ".columns", "");
            findings.add(new Finding(id, source.getProperty(key).trim(),
                    java.util.Arrays.stream(columns.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList(),
                    source.getProperty(id + ".note", "").trim()));
        }
    }

    public static KnownFindings of(Properties source) {
        return new KnownFindings(source);
    }

    /** The known finding this failure message belongs to, if any. */
    public Optional<Finding> classify(String failureMessage) {
        if (failureMessage == null) {
            return Optional.empty();
        }
        for (Finding f : findings) {
            if (!failureMessage.contains(f.match())) {
                continue;
            }
            if (f.columns().isEmpty() || f.columns().stream().anyMatch(c -> failureMessage.contains("[" + c + "]"))) {
                return Optional.of(f);
            }
        }
        return Optional.empty();
    }
}
