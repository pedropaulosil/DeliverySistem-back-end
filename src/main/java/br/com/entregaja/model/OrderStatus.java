package br.com.entregaja.model;

public enum OrderStatus {
    RECEIVED,
    AWAITING_PAYMENT,
    PAYMENT_FAILED,
    CONFIRMED,
    PREPARING,
    OUT_FOR_DELIVERY,
    DELIVERED,
    CANCELLED
}
