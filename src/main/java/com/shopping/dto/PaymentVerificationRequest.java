package com.shopping.dto;

public record PaymentVerificationRequest(Integer orderId, String razorpayOrderId,
                                          String razorpayPaymentId, String razorpaySignature) { }
