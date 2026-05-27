package com.fintech.wallet.constants;

import java.math.BigDecimal;

public final class WalletConstants {

    private WalletConstants() {
    }

    public static final String BEARER_PREFIX = "Bearer ";
    public static final String AUTH_HEADER = "Authorization";
    public static final String CLAIM_USER_ID = "userId";
    public static final String CLAIM_ROLE = "role";

    public static final BigDecimal SYSTEM_INITIAL_BALANCE = new BigDecimal("999999999999.0000");
    public static final int SYSTEM_USER_ID = 1;
    public static final int COMMISSION_USER_ID = 2;
}
