package br.com.entregaja.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** CEP (ViaCEP) + geocoding (Nominatim), com fallback deterministico para funcionar offline. */
@Service
public class GeoService {
    public record AddressView(String cep, String street, String neighborhood, String city, String state,
                              String formatted, Double latitude, Double longitude, boolean estimated) {}

    public record GeoPoint(Double latitude, Double longitude, boolean estimated) {}

    private final RestClient viacep;
    private final RestClient nominatim;
    private final ObjectMapper mapper;
    private final Map<String, AddressView> cache = new ConcurrentHashMap<>();

    public GeoService(ObjectMapper mapper) {
        this.mapper = mapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);
        this.viacep = RestClient.builder().baseUrl("https://viacep.com.br/ws")
                .requestFactory(factory).build();
        this.nominatim = RestClient.builder().baseUrl("https://nominatim.openstreetmap.org")
                .requestFactory(factory).build();
    }

    public AddressView cep(String rawCep) {
        String cep = rawCep == null ? "" : rawCep.replaceAll("\\D", "");
        if (cep.length() != 8) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Informe um CEP com 8 dígitos.");
        }
        AddressView cached = cache.get(cep);
        return cached != null ? cached : fetchCep(cep);
    }

    private AddressView fetchCep(String cep) {
        String street = "", neighborhood = "", city = "", state = "";
        try {
            String json = viacep.get().uri("/{cep}/json", cep)
                    .accept(MediaType.APPLICATION_JSON).retrieve().body(String.class);
            JsonNode node = mapper.readTree(json);
            if (!node.path("erro").asBoolean(false)) {
                street = node.path("logradouro").asText("");
                neighborhood = node.path("bairro").asText("");
                city = node.path("localidade").asText("");
                state = node.path("uf").asText("");
            }
        } catch (Exception ignored) {
            // Offline: mantem os campos vazios e usa coordenadas estimadas.
        }

        StringBuilder formatted = new StringBuilder();
        if (!street.isBlank()) formatted.append(street);
        if (!neighborhood.isBlank()) formatted.append(formatted.length() > 0 ? ", " : "").append(neighborhood);
        if (!city.isBlank()) formatted.append(formatted.length() > 0 ? " - " : "").append(city);
        if (!state.isBlank()) formatted.append("/").append(state);
        if (formatted.length() == 0) formatted.append("CEP ").append(cep);

        GeoPoint point = geocode(formatted + ", Brasil");
        AddressView view = new AddressView(cep, street, neighborhood, city, state,
                formatted.toString(), point.latitude(), point.longitude(), point.estimated());
        if (cache.size() < 500) cache.put(cep, view);
        return view;
    }

    public GeoPoint geocode(String address) {
        if (address == null || address.isBlank()) return fallback(address == null ? "" : address);
        try {
            String json = nominatim.get()
                    .uri(uriBuilder -> uriBuilder.path("/search")
                            .queryParam("format", "jsonv2")
                            .queryParam("limit", 1)
                            .queryParam("countrycodes", "br")
                            .queryParam("q", address)
                            .build())
                    .header("User-Agent", "entrega-ja/1.0 (app de entrega; contato: suporte@entregaja.local)")
                    .header("Accept-Language", "pt-BR")
                    .retrieve().body(String.class);
            JsonNode node = mapper.readTree(json);
            if (node.isArray() && !node.isEmpty()) {
                double lat = node.get(0).path("lat").asDouble(Double.NaN);
                double lon = node.get(0).path("lon").asDouble(Double.NaN);
                if (Double.isFinite(lat) && Double.isFinite(lon)) return new GeoPoint(lat, lon, false);
            }
        } catch (Exception ignored) {
            // Sem internet ou rate limit: coordenadas estimadas mantem o fluxo funcional.
        }
        return fallback(address);
    }

    /** Usa coordenadas informadas; se faltarem, geocoda o texto; se falhar, estima. */
    public GeoPoint resolve(String address, Double latitude, Double longitude) {
        if (isValid(latitude, longitude)) return new GeoPoint(latitude, longitude, false);
        return geocode(address);
    }

    public boolean isValid(Double latitude, Double longitude) {
        return latitude != null && longitude != null
                && Double.isFinite(latitude) && Double.isFinite(longitude)
                && latitude >= -90 && latitude <= 90 && longitude >= -180 && longitude <= 180
                && !(latitude == 0 && longitude == 0);
    }

    /** Distancia em linha reta, usada para compor a previsao quando nao ha rota viaria. */
    public double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * r * Math.asin(Math.min(1, Math.sqrt(a)));
    }

    private GeoPoint fallback(String seed) {
        int hash = Math.abs(seed.hashCode());
        double lat = -23.46 - (hash % 70) / 1000.0;
        double lon = -46.60 - ((hash / 13) % 90) / 1000.0;
        return new GeoPoint(lat, lon, true);
    }
}
