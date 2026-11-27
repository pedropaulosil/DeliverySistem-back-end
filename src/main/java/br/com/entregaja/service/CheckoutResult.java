package br.com.entregaja.service;

import br.com.entregaja.model.CustomerOrder;
import br.com.entregaja.model.Payment;

/** Resultado do checkout: o token de rastreio so e entregue uma vez, ao cliente da requisicao. */
public record CheckoutResult(CustomerOrder order, String trackingToken, Payment payment) {}
