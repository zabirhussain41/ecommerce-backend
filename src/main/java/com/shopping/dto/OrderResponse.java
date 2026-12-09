package com.shopping.dto;

import com.shopping.model.Order;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(Integer id, Integer userId, BigDecimal totalAmount, String status,
                            String paymentStatus, String paymentMethod, String razorpayOrderId,
                            String razorpayPaymentId, com.shopping.model.ShippingAddress shippingAddress,
                            List<OrderItemResponse> items, LocalDateTime createdAt, LocalDateTime updatedAt) {
    public static OrderResponse from(Order order) {
        List<OrderItemResponse> items = order.getItems() == null ? List.of()
                : order.getItems().stream().map(OrderItemResponse::from).toList();
        return new OrderResponse(order.getId(), order.getUserId(), order.getTotalAmount(),
                order.getStatus() == null ? null : order.getStatus().name(),
                order.getPaymentStatus() == null ? null : order.getPaymentStatus().name(),
                order.getPaymentMethod(), order.getRazorpayOrderId(), order.getRazorpayPaymentId(),
                order.getShippingAddress(), items, order.getCreatedAt(), order.getUpdatedAt());
    }
}
