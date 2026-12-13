package com.parcelhub.model;

import java.util.ArrayList;
import java.util.List;

/** An address-book entry (sender or recipient). */
public class Address {
    private String id;
    private String ownerUsername;
    private String label;
    private String contactName;
    private String phone;
    private String email;
    private String street;
    private String city;
    private String postalCode;
    private boolean defaultSender;

    public Address(String id, String ownerUsername, String label, String contactName, String phone, String email,
                   String street, String city, String postalCode, boolean defaultSender) {
        this.id = id;
        this.ownerUsername = ownerUsername;
        this.label = label;
        this.contactName = contactName;
        this.phone = phone;
        this.email = email;
        this.street = street;
        this.city = city;
        this.postalCode = postalCode;
        this.defaultSender = defaultSender;
    }

    /** Snapshot copy so later address-book edits do not rewrite a shipment's history. */
    public Address copy() {
        return new Address(id, ownerUsername, label, contactName, phone, email, street, city, postalCode, defaultSender);
    }

    /** Validation used by the address book and by pickup validation. */
    public List<String> validate() {
        List<String> errors = new ArrayList<>();
        String nameError = com.parcelhub.core.TextRules.checkName(contactName, "Contact name");
        if (nameError != null) errors.add(nameError);
        String streetError = com.parcelhub.core.TextRules.checkStreet(street);
        if (streetError != null) errors.add(streetError);
        if (!CityDirectory.isKnown(city)) errors.add("City '" + city + "' is not in the service directory.");
        if (phone == null || !phone.matches("01[0125]\\d{8}")) errors.add("Phone must be an 11-digit Egyptian mobile (e.g. 01012345678).");
        if (email != null && !email.isEmpty() && !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) errors.add("E-mail format is invalid.");
        if (postalCode != null && !postalCode.isEmpty() && !postalCode.matches("\\d{5}")) errors.add("Postal code must have 5 digits.");
        return errors;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    public String oneLine() {
        return contactName + ", " + street + ", " + city + (postalCode == null || postalCode.isEmpty() ? "" : " " + postalCode);
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getOwnerUsername() { return ownerUsername; }
    public void setOwnerUsername(String ownerUsername) { this.ownerUsername = ownerUsername; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getContactName() { return contactName; }
    public void setContactName(String contactName) { this.contactName = contactName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getStreet() { return street; }
    public void setStreet(String street) { this.street = street; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getPostalCode() { return postalCode; }
    public void setPostalCode(String postalCode) { this.postalCode = postalCode; }
    public boolean isDefaultSender() { return defaultSender; }
    public void setDefaultSender(boolean defaultSender) { this.defaultSender = defaultSender; }

    @Override
    public String toString() {
        return label + " — " + contactName + " (" + city + ")";
    }
}
