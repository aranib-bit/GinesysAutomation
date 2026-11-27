package com.gsl.rules.edit;

/**
 * Where a rule applies. A more specific layer wins over a less specific one with the same rule id (PAGE > FAMILY > MODULE > GLOBAL).
 * A FAMILY is not a sub-level of a MODULE: Vendor, Customer and Channel belong to one family although they live in different modules, so a
 * page declares its module AND its families (see {@link PageProfile}).
 */
public enum RuleLayer {
    /** Every Ginesys page. */
    GLOBAL(0),
    /** One module (e.g. Finance). */
    MODULE(1),
    /** A set of pages that behave alike, possibly across modules (Voucher, Journal, Party master). */
    FAMILY(2),
    /** One page (AP Voucher, AR Voucher, General Voucher ...). */
    PAGE(3);

    private final int precedence;

    RuleLayer(int precedence) {
        this.precedence = precedence;
    }

    public int precedence() {
        return precedence;
    }
}
