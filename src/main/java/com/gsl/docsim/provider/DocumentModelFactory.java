package com.gsl.docsim.provider;

import com.gsl.docsim.model.AttachmentSubject;
import com.gsl.docsim.model.AttachmentType;
import com.gsl.docsim.model.DocumentModel;
import com.gsl.docsim.model.DocumentModel.BankDetails;
import com.gsl.docsim.model.DocumentModel.LineItem;
import com.gsl.docsim.model.DocumentModel.Party;
import com.gsl.docsim.model.DocumentModel.PaymentInfo;
import com.gsl.utils.Faker.party.IndianIdentifiers;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Builds the content of a supporting document from what the test knows ({@link AttachmentSubject}); anything unknown is generated, valid and
 * seeded: the same type + subject + seed always gives the same model. Pure function of its inputs (no clock, no thread state).
 */
public final class DocumentModelFactory {

    private static final String[] BANKS = {"State Bank of India", "HDFC Bank", "ICICI Bank", "Axis Bank", "Kotak Mahindra Bank", "Punjab National Bank",
            "Bank of Baroda", "Canara Bank", "IndusInd Bank", "Yes Bank"};
    private static final String[] CITIES = {"Kolkata", "Mumbai", "Delhi", "Chennai", "Bengaluru", "Pune", "Hyderabad", "Ahmedabad", "Jaipur", "Lucknow"};
    private static final String[] STREETS = {"MG Road", "Park Street", "Station Road", "Industrial Area Phase II", "Netaji Subhas Road", "Church Street",
            "Civil Lines", "Gandhi Nagar"};
    private static final String[] ITEMS = {"Cotton Fabric 40s", "Polyester Yarn", "Packing Carton 5-ply", "Stitching Thread", "Hang Tags", "Poly Bags",
            "Buttons Assorted", "Zipper 7 inch", "Elastic Roll", "Label Woven"};
    private static final String[] SUFFIXES = {"Traders", "Enterprises", "Industries", "Textiles", "Agencies", "Exports", "Distributors"};
    private static final String[] STATES = {"West Bengal", "Maharashtra", "Delhi", "Tamil Nadu", "Karnataka", "Gujarat", "Telangana", "Rajasthan",
            "Uttar Pradesh", "Madhya Pradesh"};

    private static final String[] FOOD = {"Paneer Butter Masala", "Dal Makhani", "Butter Naan", "Veg Biryani", "Chicken Tikka", "Masala Dosa", "Cold Coffee",
            "Fresh Lime Soda", "Gulab Jamun", "Mineral Water"};
    private static final String[] VEHICLE_PREFIX = {"WB 02", "MH 12", "DL 01", "TN 09", "KA 05", "GJ 01", "TS 08", "RJ 14"};
    private static final String[] TRANSPORTERS = {"Shree Balaji Logistics", "Rapid Roadways", "Eastern Freight Carriers", "National Cargo Movers", "Bharat Transport Co"};
    private static final String[] COURIERS = {"Express Couriers", "Swift Parcel Service", "Metro Courier Network", "Prime Dispatch"};
    private static final String[] HOTELS = {"Hotel Grand Residency", "The Park Inn", "Hotel Sunrise Palace", "Lakeview Suites", "City Centre Lodge"};
    private static final String[] FUEL_STATIONS = {"Highway Fuel Point", "Sunrise Petroleum", "National Fuel Station", "City Service Station"};

    private DocumentModelFactory() {}

    public static DocumentModel build(AttachmentType type, AttachmentSubject s, long seed) {
        Random r = new Random(seed * 31 + type.ordinal());
        Party issuer = party(r, s.partyName(), s.gstin(), s.pan(), s.address(), s.city(), s.pin());
        Party recipient = party(r, s.ownerSite() == null ? null : s.ownerSite() + " (Owner)", null, null, null, null, null);
        BankDetails bank = BankDetails.builder()
                .bankName(orElse(s.bankName(), () -> pick(BANKS, r)))
                .branch(pick(CITIES, r) + " Main Branch")
                .accountNo(orElse(s.bankAccount(), () -> IndianIdentifiers.bankAccount(r)))
                .ifsc(orElse(s.ifsc(), () -> IndianIdentifiers.ifsc(r))).build();

        LocalDate date = s.date() != null ? s.date() : LocalDate.of(2000, 1, 1).plusDays(r.nextInt(9000));
        BigDecimal total = s.amount() != null && s.amount().signum() > 0 ? s.amount().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.valueOf(1000 + r.nextInt(500000), 2).multiply(BigDecimal.TEN).setScale(2, RoundingMode.HALF_UP);

        BigDecimal rate = BigDecimal.valueOf(new int[]{5, 12, 18, 28}[r.nextInt(4)]);
        BigDecimal taxable = total.multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(100).add(rate), 2, RoundingMode.HALF_UP);
        BigDecimal tax = total.subtract(taxable);
        boolean interState = !stateCode(issuer.getGstin()).equals(stateCode(recipient.getGstin()));
        BigDecimal half = tax.divide(BigDecimal.valueOf(2), 2, RoundingMode.DOWN);

        List<LineItem> items = items(r, taxable, type);
        String reference = orElse(s.reference(), () -> prefix(type) + "/" + date.getYear() + "/" + (1000 + r.nextInt(9000)));
        String utr = s.instrumentNo() != null ? s.instrumentNo() : "UTR" + (100000000000L + (long) (r.nextDouble() * 899999999999L));

        PaymentInfo payment = PaymentInfo.builder().mode(orElse(s.paymentMode(), () -> "NEFT")).reference(utr).date(date)
                .instrumentNo(s.instrumentNo()).instrumentDate(s.instrumentDate()).status("SUCCESS").build();

        java.util.Map<String, String> extra = extras(r, issuer, recipient, total, date);
        List<DocumentModel.Txn> txns = type == AttachmentType.BANK_STATEMENT ? transactions(r, date, total) : List.of();

        return DocumentModel.builder().type(type).extra(extra).transactions(txns).title(type.title()).documentNumber(reference).documentDate(date)
                .dueDate(date.plusDays(30)).currencySymbol("₹").issuer(issuer).recipient(recipient).bank(bank).items(items)
                .taxableAmount(taxable).cgst(interState ? BigDecimal.ZERO.setScale(2) : half).sgst(interState ? BigDecimal.ZERO.setScale(2) : tax.subtract(half))
                .igst(interState ? tax : BigDecimal.ZERO.setScale(2)).gstRate(rate).total(total).amountInWords(AmountInWords.rupees(total))
                .payment(payment).remarks(s.narration())
                .qrPayload("INV:" + reference + "|GSTIN:" + issuer.getGstin() + "|AMT:" + total.toPlainString() + "|DT:" + date).build();
    }

    private static Party party(Random r, String name, String gstin, String pan, String address, String city, String pin) {
        String resolvedPan = IndianIdentifiers.isValidPan(pan) ? pan : IndianIdentifiers.companyPan(r);
        String resolvedGstin = IndianIdentifiers.isValidGstin(gstin) ? gstin
                : IndianIdentifiers.gstin(IndianIdentifiers.randomStateCode(r), resolvedPan, 1 + r.nextInt(9));
        String resolvedCity = orElse(city, () -> pick(CITIES, r));
        String resolvedName = orElse(name, () -> pick(CITIES, r) + " " + pick(SUFFIXES, r));
        return Party.builder().name(resolvedName).gstin(resolvedGstin).pan(resolvedGstin.substring(2, 12))
                .address(orElse(address, () -> (1 + r.nextInt(300)) + ", " + pick(STREETS, r))).city(resolvedCity)
                .state(pick(STATES, r)).pin(orElse(pin, () -> IndianIdentifiers.pin(r)))
                .phone(IndianIdentifiers.mobile(r))
                .email(resolvedName.toLowerCase().replaceAll("[^a-z0-9]+", "") + "@example.com").build();
    }

    private static List<LineItem> items(Random r, BigDecimal taxable, AttachmentType type) {
        int n = 1 + r.nextInt(3);
        List<LineItem> items = new ArrayList<>();
        BigDecimal remaining = taxable;
        for (int i = 1; i <= n; i++) {
            BigDecimal amount = i == n ? remaining : remaining.multiply(BigDecimal.valueOf(30 + r.nextInt(40), 2)).setScale(2, RoundingMode.HALF_UP);
            remaining = remaining.subtract(amount);
            int qty = 1 + r.nextInt(100);
            BigDecimal rate = amount.divide(BigDecimal.valueOf(qty), 2, RoundingMode.HALF_UP);
            items.add(LineItem.builder().serial(i).description(itemName(r, type, i)).hsn(String.valueOf(5000 + r.nextInt(4999)))
                    .quantity(qty).rate(rate).amount(amount).build());
        }
        return items;
    }

    private static String itemName(Random r, AttachmentType type, int serial) {
        return switch (type) {
            case RESTAURANT_BILL -> pick(FOOD, r);
            case HOTEL_BILL -> serial == 1 ? "Room tariff - Deluxe" : serial == 2 ? "Breakfast" : "Laundry service";
            case PETROL_RECEIPT -> r.nextBoolean() ? "Diesel (HSD)" : "Petrol (MS)";
            case TRANSPORT_RECEIPT -> "Freight charges - " + (serial == 1 ? "line haul" : serial == 2 ? "loading/unloading" : "detention");
            case COURIER_RECEIPT -> serial == 1 ? "Courier charges" : serial == 2 ? "Fuel surcharge" : "Insurance";
            default -> pick(ITEMS, r);
        };
    }

    private static java.util.Map<String, String> extras(Random r, Party issuer, Party recipient, BigDecimal total, LocalDate date) {
        java.util.Map<String, String> x = new java.util.LinkedHashMap<>();
        x.put("vehicleNo", pick(VEHICLE_PREFIX, r) + " " + (char) ('A' + r.nextInt(26)) + (char) ('A' + r.nextInt(26)) + " " + (1000 + r.nextInt(9000)));
        x.put("transporter", pick(TRANSPORTERS, r));
        x.put("lrNo", "LR" + (100000 + r.nextInt(900000)));
        x.put("fromCity", issuer.getCity());
        x.put("toCity", recipient.getCity());
        x.put("courier", pick(COURIERS, r));
        x.put("awbNo", String.valueOf(1_000_000_000L + (long) (r.nextDouble() * 8_999_999_999L)));
        x.put("weightKg", String.valueOf(1 + r.nextInt(40)));
        x.put("hotel", pick(HOTELS, r));
        x.put("nights", String.valueOf(1 + r.nextInt(4)));
        x.put("roomNo", String.valueOf(100 + r.nextInt(400)));
        x.put("guest", "Mr. " + pick(SUFFIXES, r).substring(0, 3) + "ra");
        x.put("station", pick(FUEL_STATIONS, r));
        BigDecimal pricePerLitre = BigDecimal.valueOf(9000 + r.nextInt(1500), 2);
        x.put("pricePerLitre", pricePerLitre.toPlainString());
        x.put("litres", total.divide(pricePerLitre, 2, RoundingMode.HALF_UP).toPlainString());
        x.put("tableNo", String.valueOf(1 + r.nextInt(30)));
        x.put("billNo", String.valueOf(1000 + r.nextInt(9000)));
        x.put("challanNo", "DC/" + date.getYear() + "/" + (1000 + r.nextInt(9000)));
        x.put("dob", LocalDate.of(1965, 1, 1).plusDays(r.nextInt(12000)).toString());
        x.put("fatherName", pick(SUFFIXES, r).substring(0, 4) + " Lal");
        x.put("constitution", new String[]{"Proprietorship", "Partnership", "Private Limited Company"}[r.nextInt(3)]);
        x.put("liabilityDate", date.minusDays(200 + r.nextInt(2000)).toString());
        x.put("packages", String.valueOf(1 + r.nextInt(50)));
        x.put("grossWeight", String.valueOf(5 + r.nextInt(500)));
        return x;
    }

    private static List<DocumentModel.Txn> transactions(Random r, LocalDate date, BigDecimal anchor) {
        List<DocumentModel.Txn> rows = new ArrayList<>();
        BigDecimal balance = anchor.multiply(BigDecimal.valueOf(3)).setScale(2, RoundingMode.HALF_UP);
        LocalDate d = date.minusDays(20);
        String[] narr = {"NEFT-", "UPI-", "IMPS-", "CHQ DEP-", "ATM WDL-", "NACH DR-"};
        for (int i = 0; i < 8; i++) {
            d = d.plusDays(1 + r.nextInt(3));
            boolean credit = r.nextBoolean();
            BigDecimal amt = BigDecimal.valueOf(500 + r.nextInt(90000), 2).multiply(BigDecimal.TEN).setScale(2, RoundingMode.HALF_UP);
            balance = credit ? balance.add(amt) : balance.subtract(amt);
            rows.add(DocumentModel.Txn.builder().date(d).narration(pick(narr, r) + (10000000 + r.nextInt(89999999))).reference("REF" + (100000 + r.nextInt(899999)))
                    .debit(credit ? null : amt).credit(credit ? amt : null).balance(balance).build());
        }
        return rows;
    }

    private static String stateCode(String gstin) {
        return gstin == null || gstin.length() < 2 ? "" : gstin.substring(0, 2);
    }

    private static String prefix(AttachmentType type) {
        return switch (type) {
            case PURCHASE_INVOICE -> "INV";
            case NEFT_RECEIPT, RTGS_RECEIPT, UPI_RECEIPT -> "TXN";
            case CANCELLED_CHEQUE -> "CHQ";
            case SALES_INVOICE -> "SI";
            case DELIVERY_CHALLAN -> "DC";
            case PACKING_LIST -> "PL";
            case BANK_STATEMENT, BANK_ADVICE -> "BNK";
            case TRANSPORT_RECEIPT -> "TR";
            case COURIER_RECEIPT -> "CR";
            case HOTEL_BILL -> "HB";
            case PETROL_RECEIPT -> "FR";
            case RESTAURANT_BILL -> "RB";
            case VENDOR_QUOTATION -> "QTN";
            case PURCHASE_ORDER -> "PO";
            case AGREEMENT -> "AGR";
            case LETTERHEAD -> "REF";
            default -> "DOC";
        };
    }

    private static String pick(String[] values, Random r) {
        return values[r.nextInt(values.length)];
    }

    private static String orElse(String value, java.util.function.Supplier<String> fallback) {
        return value != null && !value.isBlank() ? value : fallback.get();
    }
}
