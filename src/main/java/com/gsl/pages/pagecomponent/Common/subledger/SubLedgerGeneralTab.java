package com.gsl.pages.pagecomponent.Common.subledger;

import com.gsl.enums.SubLedgerTab;
import com.gsl.pages.pagecomponent.Common.subledger.general.ClassificationPanel;
import com.gsl.pages.pagecomponent.Common.subledger.general.SubLedgerBillingDetailsPanel;
import com.gsl.pages.pagecomponent.Common.subledger.general.SubLedgerClassPanel;
import com.gsl.pages.pagecomponent.Common.subledger.general.SubLedgerGeneralInformationPanel;
import com.gsl.pages.pagecomponent.Common.subledger.general.SubLedgerShippingDetailsPanel;
import com.gsl.utils.Selenium.tab.ExtJsTabs;
import org.openqa.selenium.By;

/**
 * Common General tab coordinator inside any Sub-Ledger Add/Edit modal window.
 * Composes sub-components:
 * <ul>
 *   <li>{@link #information()}: Company Type, Industry Type, Product Type, Brand, Owner</li>
 *   <li>{@link #generalSettings()}: Class Name, AR Ledger, Transporter, Remarks</li>
 *   <li>{@link #billingDetails()}: Contact Person, Mobile, Address, City, Pin, Email, Website</li>
 *   <li>{@link #shippingDetails()}: Same as Billing, Shipping Contact, Address, City, Pin</li>
 * </ul>
 */
public class SubLedgerGeneralTab {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;

    private static final class Loc {
        private static final By TAB_GENERAL = By.xpath(WINDOW_CONTAINER + "//span[normalize-space()='" + SubLedgerTab.GENERAL.label() + "' and contains(@class,'x-tab-inner')]");
    }

    private final SubLedgerGeneralInformationPanel informationPanel = new SubLedgerGeneralInformationPanel();
    private final SubLedgerClassPanel classPanel = new SubLedgerClassPanel();
    private final SubLedgerBillingDetailsPanel billingPanel = new SubLedgerBillingDetailsPanel();
    private final SubLedgerShippingDetailsPanel shippingPanel = new SubLedgerShippingDetailsPanel();

    public SubLedgerGeneralTab switchToTab() {
        ExtJsTabs.select(WINDOW_CONTAINER, SubLedgerTab.GENERAL.label());
        return this;
    }

    // ─── Sub-Component Accessors ──────────────────────────────────────────────

    public SubLedgerGeneralInformationPanel information() {
        return informationPanel;
    }

    public SubLedgerClassPanel generalSettings() {
        return classPanel;
    }

    public ClassificationPanel classification() {
        return classPanel.classification();
    }

    public SubLedgerBillingDetailsPanel billingDetails() {
        return billingPanel;
    }

    public SubLedgerShippingDetailsPanel shippingDetails() {
        return shippingPanel;
    }

    // ─── Convenience Delegation Methods ───────────────────────────────────────

    public SubLedgerGeneralTab selectCompanyType(String companyType) {
        informationPanel.selectCompanyType(companyType);
        return this;
    }

    public SubLedgerGeneralTab selectIndustryType(String industryType) {
        informationPanel.selectIndustryType(industryType);
        return this;
    }

    public SubLedgerGeneralTab selectClassName(String className) {
        classPanel.selectClassName(className);
        return this;
    }

    public SubLedgerGeneralTab selectArLedger(String arLedger) {
        classPanel.selectArLedger(arLedger);
        return this;
    }

    public SubLedgerGeneralTab selectArApLedger(String arApLedger) {
        classPanel.selectArApLedger(arApLedger);
        return this;
    }

    public SubLedgerGeneralTab setIsMarketplace(boolean isMarketplace) {
        classPanel.setIsMarketplace(isMarketplace);
        return this;
    }

    public SubLedgerGeneralTab setRecalculateTax(boolean recalculateTax) {
        classPanel.setRecalculateTax(recalculateTax);
        return this;
    }

    public SubLedgerGeneralTab setAllowAutoGstDocNumber(boolean allow) {
        classPanel.setAllowAutoGstDocNumber(allow);
        return this;
    }

    public SubLedgerGeneralTab selectModeOfOperations(String mode) {
        classPanel.selectModeOfOperations(mode);
        return this;
    }

    public SubLedgerGeneralTab setChequeLabel(String chequeLabel) {
        classPanel.setChequeLabel(chequeLabel);
        return this;
    }

    public SubLedgerGeneralTab setPanDetails(boolean available, String panNo) {
        classPanel.setPanDetails(available, panNo);
        return this;
    }

    public SubLedgerGeneralTab setMarketplaceChannelCode(String code) {
        classPanel.setMarketplaceChannelCode(code);
        return this;
    }

    public SubLedgerGeneralTab selectGstCategory(String gstCategory) {
        classPanel.selectGstCategory(gstCategory);
        return this;
    }

    public SubLedgerGeneralTab setGstin(String gstin) {
        classPanel.setGstin(gstin);
        return this;
    }

    public SubLedgerGeneralTab selectGstState(String state) {
        classPanel.selectGstState(state);
        return this;
    }

    public SubLedgerGeneralTab setBillingAddress(String address) {
        billingPanel.setAddress(address);
        return this;
    }

    public SubLedgerGeneralTab selectBillingCity(String city) {
        billingPanel.selectCity(city);
        return this;
    }

    public SubLedgerGeneralTab setBillingPinCode(String pinCode) {
        billingPanel.setPinCode(pinCode);
        return this;
    }

    public SubLedgerGeneralTab setBillingMobile(String mobile) {
        billingPanel.setMobileNo(mobile);
        return this;
    }

    public SubLedgerGeneralTab setContactPerson(String contactPerson) {
        billingPanel.setContactPerson(contactPerson);
        return this;
    }

    public SubLedgerGeneralTab setMobileNo(String mobileNo) {
        billingPanel.setMobileNo(mobileNo);
        return this;
    }

    public SubLedgerGeneralTab setAddress(String address) {
        billingPanel.setAddress(address);
        return this;
    }

    public SubLedgerGeneralTab selectCity(String city) {
        billingPanel.selectCity(city);
        return this;
    }

    public SubLedgerGeneralTab setPincode(String pincode) {
        billingPanel.setPinCode(pincode);
        return this;
    }

    public SubLedgerGeneralTab setShippingSameAsBilling(boolean sameAsBilling) {
        shippingPanel.setSameAsBilling(sameAsBilling);
        return this;
    }

    public SubLedgerGeneralTab setProductType(String productType) {
        informationPanel.setProductType(productType);
        return this;
    }

    public SubLedgerGeneralTab setBrandName(String brandName) {
        informationPanel.setBrandName(brandName);
        return this;
    }

    public SubLedgerGeneralTab setDirectorOwnerName(String ownerName) {
        informationPanel.setDirectorOwnerName(ownerName);
        return this;
    }

    public SubLedgerGeneralTab setTransporterName(String transporter) {
        classification().selectTransporter(transporter);
        return this;
    }

    public SubLedgerGeneralTab setRemarks(String remarks) {
        classification().setRemarks(remarks);
        return this;
    }

    public SubLedgerGeneralTab setBillingDistrict(String district) {
        billingPanel.setDistrict(district);
        return this;
    }

    public SubLedgerGeneralTab setBillingEmail(String email) {
        billingPanel.setEmail(email);
        return this;
    }

    public SubLedgerGeneralTab setBillingWebsite(String website) {
        billingPanel.setWebsite(website);
        return this;
    }
}
