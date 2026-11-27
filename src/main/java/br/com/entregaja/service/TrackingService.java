package br.com.entregaja.service;

import br.com.entregaja.model.*;
import br.com.entregaja.repository.CourierPositionRepository;
import br.com.entregaja.repository.CourierRepository;
import br.com.entregaja.repository.DeliveryRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Motor de acompanhamento. A posicao e interpolada ao longo da rota loja -> cliente.
 * O tempo da simulacao e configuravel; em demonstracao o trajeto dura poucos minutos
 * enquanto a previsao exibida ao usuario usa o prazo real da loja.
 */
@Service
public class TrackingService {
    private static final double DEFAULT_LAT = -23.5505;
    private static final double DEFAULT_LNG = -46.6333;

    private final DeliveryRepository deliveries;
    private final CourierRepository couriers;
    private final CourierPositionRepository positions;
    private final GeoService geo;
    private final long simulationSeconds;

    public TrackingService(DeliveryRepository deliveries, CourierRepository couriers,
                           CourierPositionRepository positions, GeoService geo,
                           @Value("${app.tracking.simulation-seconds:240}") long simulationSeconds) {
        this.deliveries = deliveries;
        this.couriers = couriers;
        this.positions = positions;
        this.geo = geo;
        this.simulationSeconds = Math.max(30, simulationSeconds);
    }

    /** Chamado quando o pagamento e aprovado: cria a entrega e posiciona o entregador na loja. */
    @Transactional
    public Delivery start(CustomerOrder order, GeoService.GeoPoint customerPoint) {
        Store store = order.getItems().get(0).getStore();
        GeoService.GeoPoint origin = new GeoService.GeoPoint(
                store.getLatitude() != null ? store.getLatitude() : DEFAULT_LAT,
                store.getLongitude() != null ? store.getLongitude() : DEFAULT_LNG,
                store.getLatitude() == null || store.getLongitude() == null);

        Courier courier = couriers.findByActiveTrueOrderByIdAsc().stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        org.springframework.http.HttpStatus.CONFLICT, "Nenhum entregador disponível no momento."));

        int minutes = store.getDeliveryMaxMinutes() != null ? store.getDeliveryMaxMinutes() : 45;
        Delivery delivery = new Delivery(order, courier,
                origin.latitude(), origin.longitude(),
                customerPoint.latitude(), customerPoint.longitude(),
                OffsetDateTime.now().plusMinutes(minutes),
                geo.distanceKm(origin.latitude(), origin.longitude(),
                        customerPoint.latitude(), customerPoint.longitude()));
        deliveries.save(delivery);
        positions.save(new CourierPosition(delivery, courier, origin.latitude(), origin.longitude()));

        courier.setLatitude(origin.latitude());
        courier.setLongitude(origin.longitude());
        couriers.save(courier);

        order.setStatus(OrderStatus.PREPARING);
        order.setUpdatedAt(OffsetDateTime.now());
        return delivery;
    }

    /** Avanca todas as entregas ativas a cada tick. */
    @Scheduled(fixedDelayString = "${app.tracking.tick-ms:4000}")
    @Transactional
    public void advance() {
        OffsetDateTime now = OffsetDateTime.now();
        for (Delivery delivery : deliveries.findByStatusIn(
                List.of(DeliveryStatus.WAITING, DeliveryStatus.PREPARING, DeliveryStatus.ON_ROUTE))) {
            long elapsed = Duration.between(delivery.getStartedAt(), now).toMillis();
            double fraction = Math.min(1.0, Math.max(0.0, elapsed / (double) (simulationSeconds * 1000L)));
            double eased = fraction * fraction * (3 - 2 * fraction);

            double dz = Math.sin(fraction * Math.PI * 4) * 0.00045 * (1 - fraction);
            double lat = lerp(delivery.getStoreLatitude(), delivery.getCustomerLatitude(), eased) + dz;
            double lng = lerp(delivery.getStoreLongitude(), delivery.getCustomerLongitude(), eased) + dz;

            delivery.setProgress(fraction * 100.0);
            if (fraction >= 1.0) {
                delivery.setStatus(DeliveryStatus.DELIVERED);
                delivery.setDeliveredAt(now);
                delivery.setEtaAt(now);
                delivery.getOrder().setStatus(OrderStatus.DELIVERED);
                delivery.getOrder().setUpdatedAt(now);
            } else if (fraction >= 0.25) {
                delivery.setStatus(DeliveryStatus.ON_ROUTE);
                delivery.getOrder().setStatus(OrderStatus.OUT_FOR_DELIVERY);
                delivery.getOrder().setUpdatedAt(now);
            } else {
                delivery.setStatus(DeliveryStatus.PREPARING);
            }

            positions.save(new CourierPosition(delivery, delivery.getCourier(), lat, lng));
            Courier courier = delivery.getCourier();
            courier.setLatitude(lat);
            courier.setLongitude(lng);
            couriers.save(courier);
        }
    }

    private double lerp(double from, double to, double fraction) {
        return from + (to - from) * fraction;
    }
}
