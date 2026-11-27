package br.com.entregaja.service;

import br.com.entregaja.model.Coupon;
import br.com.entregaja.repository.CouponRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class CouponService {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final CouponRepository coupons;

    public CouponService(CouponRepository coupons) {
        this.coupons = coupons;
    }

    /** Cupons ativos cujo horário de liberação já passou. */
    public List<Coupon> available() {
        LocalTime now = LocalTime.now();
        return coupons.findByActiveTrueOrderByDiscountValueDesc().stream()
                .filter(coupon -> coupon.getReleaseTime() == null || !now.isBefore(coupon.getReleaseTime()))
                .toList();
    }

    /** Valida o código para o subtotal e a categoria da loja e devolve o desconto aplicável. */
    public BigDecimal discountFor(String code, BigDecimal subtotal, String categoryName) {
        if (code == null || code.isBlank()) {
            return BigDecimal.ZERO;
        }

        Coupon coupon = coupons.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cupom inválido."));

        if (!coupon.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Este cupom não está mais disponível.");
        }
        if (coupon.getReleaseTime() != null && LocalTime.now().isBefore(coupon.getReleaseTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Este cupom será liberado às " + coupon.getReleaseTime().format(TIME) + ".");
        }
        if (subtotal.compareTo(coupon.getMinOrderValue()) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Pedido mínimo de R$ " + coupon.getMinOrderValue().toPlainString() + " para este cupom.");
        }
        if (coupon.getCategoryScope() != null
                && !coupon.getCategoryScope().equalsIgnoreCase(categoryName)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cupom válido apenas em " + coupon.getCategoryScope() + ".");
        }

        return coupon.getDiscountValue().min(subtotal);
    }
}
