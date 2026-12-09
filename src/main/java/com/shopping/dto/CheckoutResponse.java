package com.shopping.dto;

import java.math.BigDecimal;

public record CheckoutResponse(Integer orderId, String razorpayOrderId, long amount,
                               String currency, String razorpayKeyId, BigDecimal total) { }
