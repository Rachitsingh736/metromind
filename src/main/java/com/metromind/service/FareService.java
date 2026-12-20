package com.metromind.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Academic demo fare: 10 rupees plus 5 rupees per started kilometre.
 * This is a project rule, not an official Delhi Metro fare.
 */
public class FareService {

    private static final BigDecimal BASE_FARE =
            BigDecimal.valueOf(10);

    private static final BigDecimal PER_KM_FARE =
            BigDecimal.valueOf(5);

    public BigDecimal calculateFare(double distance) {

        if (!Double.isFinite(distance) || distance <= 0) {
            throw new IllegalArgumentException(
                    "Journey distance must be greater than zero."
            );
        }

        long chargedKilometres = (long) Math.ceil(distance);

        BigDecimal distanceFare = PER_KM_FARE.multiply(
                BigDecimal.valueOf(chargedKilometres)
        );

        return BASE_FARE.add(distanceFare)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
