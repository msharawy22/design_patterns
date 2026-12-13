package com.parcelhub.carrier;

/** One entry in a courier's service catalog (e.g. "FastEx Express"). */
public class CarrierService {
    private final String carrierName;
    private final String code;
    private final String name;
    private final ServiceLevel level;
    private final double baseFee;
    private final double perKg;
    private final double perKm;
    private final int baseDays;
    private final double maxWeightKg;
    private final double maxDistanceKm;
    private final boolean saturdayDelivery;
    private final boolean insuranceAvailable;

    public CarrierService(String carrierName, String code, String name, ServiceLevel level, double baseFee,
                          double perKg, double perKm, int baseDays, double maxWeightKg, double maxDistanceKm,
                          boolean saturdayDelivery, boolean insuranceAvailable) {
        this.carrierName = carrierName;
        this.code = code;
        this.name = name;
        this.level = level;
        this.baseFee = baseFee;
        this.perKg = perKg;
        this.perKm = perKm;
        this.baseDays = baseDays;
        this.maxWeightKg = maxWeightKg;
        this.maxDistanceKm = maxDistanceKm;
        this.saturdayDelivery = saturdayDelivery;
        this.insuranceAvailable = insuranceAvailable;
    }

    public String getCarrierName() { return carrierName; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public ServiceLevel getLevel() { return level; }
    public double getBaseFee() { return baseFee; }
    public double getPerKg() { return perKg; }
    public double getPerKm() { return perKm; }
    public int getBaseDays() { return baseDays; }
    public double getMaxWeightKg() { return maxWeightKg; }
    public double getMaxDistanceKm() { return maxDistanceKm; }
    public boolean isSaturdayDelivery() { return saturdayDelivery; }
    public boolean isInsuranceAvailable() { return insuranceAvailable; }

    @Override
    public String toString() {
        return carrierName + " " + name;
    }
}
