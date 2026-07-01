package com.busgo.common.util;

import org.apache.commons.lang3.RandomStringUtils;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class PnrGenerator {

    /** Generates a unique 8-character alphanumeric PNR. */
    public String generate() {
        return RandomStringUtils.randomAlphanumeric(2).toUpperCase()
             + new SecureRandom().nextInt(10)
             + RandomStringUtils.randomAlphanumeric(2).toUpperCase()
             + new SecureRandom().nextInt(10)
             + RandomStringUtils.randomAlphanumeric(2).toUpperCase();
    }
}
