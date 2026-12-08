package com.rupeeroot.dto.split;

import com.rupeeroot.entity.PaymentMethod;

public record SplitSettleRequest(
        boolean recordTransaction,
        PaymentMethod paymentMethod
) {
}
