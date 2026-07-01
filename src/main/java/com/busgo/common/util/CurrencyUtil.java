package com.busgo.common.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class CurrencyUtil {
    public static BigDecimal koboToNaira(Long kobo) {
        if (kobo == null) return BigDecimal.ZERO;
        return BigDecimal.valueOf(kobo).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }
}
