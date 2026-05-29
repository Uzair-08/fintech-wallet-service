package com.fintech.wallet.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class DepositRequest {

    @NotNull(message = "{validation.amount.required}")
    @DecimalMin(value = "0.00000001", message = "{validation.amount.positive}")
    private BigDecimal amount;
}

