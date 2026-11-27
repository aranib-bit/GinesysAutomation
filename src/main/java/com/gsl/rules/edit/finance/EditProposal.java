package com.gsl.rules.edit.finance;

import java.time.LocalDate;

/** What a scenario intends to change. Only the fields a rule needs; null = not being changed. */
public record EditProposal(LocalDate newDate) {

    public static EditProposal none() {
        return new EditProposal(null);
    }

    public static EditProposal date(LocalDate newDate) {
        return new EditProposal(newDate);
    }
}
