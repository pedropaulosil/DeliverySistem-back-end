package br.com.entregaja.config;

import br.com.entregaja.model.Category;
import br.com.entregaja.model.Coupon;
import br.com.entregaja.model.Courier;
import br.com.entregaja.model.Customer;
import br.com.entregaja.model.Product;
import br.com.entregaja.model.Promotion;
import br.com.entregaja.model.Store;
import br.com.entregaja.repository.CategoryRepository;
import br.com.entregaja.repository.CouponRepository;
import br.com.entregaja.repository.CourierRepository;
import br.com.entregaja.repository.CustomerRepository;
import br.com.entregaja.repository.ProductRepository;
import br.com.entregaja.repository.PromotionRepository;
import br.com.entregaja.repository.StoreRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.LocalTime;

/** Carga inicial idempotente: só cria registros que ainda não existem e preenche lacunas antigas. */
@Configuration
public class DataSeeder {
    @Bean
    CommandLineRunner seed(CategoryRepository categories, StoreRepository stores, ProductRepository products,
                           CouponRepository coupons, PromotionRepository promotions,
                           CourierRepository couriers, CustomerRepository customers) {
        return args -> {
            Category restaurants = category(categories, "Restaurantes", "🍔");
            Category markets = category(categories, "Mercados", "🛒");
            Category pharmacy = category(categories, "Farmácias", "💊");
            Category drinks = category(categories, "Bebidas", "🧃");
            Category convenience = category(categories, "Conveniência", "🏪");
            Category snacks = category(categories, "Lanches", "🍟");
            Category meals = category(categories, "Marmita", "🍱");
            Category sweets = category(categories, "Doces & Bolos", "🍰");
            Category acai = category(categories, "Açaí", "🫐");
            Category healthy = category(categories, "Saudável", "🥗");
            Category japanese = category(categories, "Japonesa", "🍣");
            Category italian = category(categories, "Italiana", "🍝");
            Category pets = category(categories, "Pet Shops", "🐾");
            Category shopping = category(categories, "Shopping", "🛍️");
            Category wholesale = category(categories, "Atacados", "📦");
            Category soups = category(categories, "Sopas & Caldos", "🍲");
            Category beers = category(categories, "Cervejas", "🍺");

            Store burger = store(stores, "Burguer da Vila", "Hambúrgueres artesanais e acompanhamentos",
                    "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=900", "5.90", 30, 40, 4.8, restaurants, "R$ 5 off",
                    "Rua Augusta, 1200 - Consolação, São Paulo/SP", -23.5561, -46.6613);
            Store pizza = store(stores, "Forno & Massa", "Pizzas e massas preparadas na hora",
                    "https://images.unsplash.com/photo-1513104890138-7c749659a591?w=900", "7.50", 40, 50, 4.7, italian, null,
                    "Rua Harmonia, 860 - Vila Madalena, São Paulo/SP", -23.5544, -46.6912);
            Store marketStore = store(stores, "Mercadinho Central", "Itens essenciais para o dia a dia",
                    "https://images.unsplash.com/photo-1542838132-92c53300491e?w=900", "0", 20, 30, 4.6, markets, "Entrega grátis",
                    "Rua da Consolação, 2200 - Jardins, São Paulo/SP", -23.5662, -46.6686);
            Store pharmacyStore = store(stores, "Bem-Estar Farmácia", "Cuidados pessoais e higiene",
                    "https://images.unsplash.com/photo-1601600576337-c1d8a0d1373c?w=900", "6.00", 25, 35, 4.8, pharmacy, null,
                    "Av. Paulista, 900 - Bela Vista, São Paulo/SP", -23.5625, -46.6515);
            Store cafeStore = store(stores, "Café do Pátio", "Cafés, doces e pães fresquinhos",
                    "https://images.unsplash.com/photo-1445116572660-236099ec97a0?w=900", "4.90", 15, 25, 4.9, sweets, null,
                    "Rua Fradique Coutinho, 500 - Pinheiros, São Paulo/SP", -23.5620, -46.6850);
            Store drinksStore = store(stores, "Bebidas da Esquina", "Refrigerantes, sucos e gelados",
                    "https://images.unsplash.com/photo-1544145945-f90425340c7e?w=900", "0", 20, 30, 4.7, drinks, "Bebida gelada",
                    "Rua Teodoro Sampaio, 700 - Pinheiros, São Paulo/SP", -23.5602, -46.6785);
            Store beerStore = store(stores, "Gelada Express", "Cervejas geladas e gelo",
                    "https://images.unsplash.com/photo-1516594915697-87eb3b1c14ea?w=900", "5.00", 25, 35, 4.6, beers, "Em 30 min",
                    "Av. Rebouças, 1800 - Pinheiros, São Paulo/SP", -23.5660, -46.6805);
            Store snackStore = store(stores, "Lanche da Vila", "Salgados, burgers e batatas crocantes",
                    "https://images.unsplash.com/photo-1550547660-d9450f859349?w=900", "4.50", 25, 35, 4.7, snacks, "R$ 5 off",
                    "Rua Girassol, 300 - Vila Madalena, São Paulo/SP", -23.5518, -46.6890);
            Store mealStore = store(stores, "Marmita Mil Grau", "Pratos prontos, grelhados e saladas",
                    "https://images.unsplash.com/photo-1547592180-85f173990554?w=900", "0", 35, 45, 4.8, meals, "R$ 5 off",
                    "Rua Bela Cintra, 1400 - Consolação, São Paulo/SP", -23.5595, -46.6630);
            Store acaiStore = store(stores, "Açaí da Praça", "Açaí, sorvetes e complementos",
                    "https://images.unsplash.com/photo-1590301157890-4810ed352733?w=900", "4.00", 20, 30, 4.8, acai, null,
                    "Praça Victor Civita - Pinheiros, São Paulo/SP", -23.5520, -46.7040);
            Store healthyStore = store(stores, "Verde & Leve", "Saladas, bowls e opções vegetarianas",
                    "https://images.unsplash.com/photo-1512621776951-a57141f2eefd?w=900", "7.00", 30, 40, 4.7, healthy, null,
                    "Rua dos Pinheiros, 900 - Pinheiros, São Paulo/SP", -23.5650, -46.6880);
            Store sushiStore = store(stores, "Sushi Kami", "Sushis, sashimis e combinados",
                    "https://images.unsplash.com/photo-1579871494447-9811cf80d66c?w=900", "8.90", 45, 60, 4.9, japanese, null,
                    "Rua Oscar Freire, 1200 - Jardins, São Paulo/SP", -23.5680, -46.6720);
            Store petStore = store(stores, "Pet Amigo", "Ração, brinquedos e cuidados para pets",
                    "https://images.unsplash.com/photo-1589924691995-400dc9ecc119?w=900", "8.00", 40, 55, 4.6, pets, "30% off",
                    "Rua Capote Valente, 500 - Pinheiros, São Paulo/SP", -23.5615, -46.6770);
            Store mallStore = store(stores, "Shopping Center", "Moda, eletrônicos e utilidades",
                    "https://images.unsplash.com/photo-1519567241046-7f570eee3ce6?w=900", "10.00", 60, 80, 4.5, shopping, "R$ 10 off",
                    "Av. Paulista, 1578 - Bela Vista, São Paulo/SP", -23.5670, -46.6480);
            Store wholesaleStore = store(stores, "Atacadista Express", "Compras em quantidade para casa e negócio",
                    "https://images.unsplash.com/photo-1601599963565-b7f49edd1bd2?w=900", "9.90", 60, 90, 4.5, wholesale, "R$ 10 off",
                    "Rua Pio XI, 1500 - Vila Yara, São Paulo/SP", -23.5365, -46.7150);
            Store soupStore = store(stores, "Sopa da Vovó", "Sopas e caldos fresquinhos",
                    "https://images.unsplash.com/photo-1547592166-23ac45744acd?w=900", "5.50", 25, 35, 4.7, soups, null,
                    "Rua Cardoso de Almeida, 800 - Perdizes, São Paulo/SP", -23.5340, -46.6800);

            courier(couriers, "Rafael Nunes", "Moto", -23.5550, -46.6650);
            courier(couriers, "Juliana Prado", "Moto", -23.5660, -46.6890);
            courier(couriers, "Diego Martins", "Moto", -23.5410, -46.7020);

            customer(customers, "Ana Beatriz Souza", "ana.souza@exemplo.com", "(11) 98888-1001",
                    "Rua Augusta, 900 - Consolação, São Paulo/SP", -23.5520, -46.6610);
            customer(customers, "Bruno Henrique Lima", "bruno.lima@exemplo.com", "(11) 98888-2002",
                    "Rua Fradique Coutinho, 300 - Pinheiros, São Paulo/SP", -23.5590, -46.6860);
            customer(customers, "Carla Ferreira Mendes", "carla.mendes@exemplo.com", "(11) 98888-3003",
                    "Av. Paulista, 1100 - Bela Vista, São Paulo/SP", -23.5635, -46.6540);

            product(products, "Clássico da Casa", "Pão brioche, hambúrguer, queijo e molho especial",
                    "29.90", "34.90", "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=600", 40, burger);
            product(products, "Batata crocante", "Porção individual de batatas",
                    "14.90", null, "https://images.unsplash.com/photo-1573080496219-bb080dd4f877?w=600", 50, burger);
            product(products, "Pizza Margherita", "Molho de tomate, muçarela e manjericão",
                    "42.90", "49.90", "https://images.unsplash.com/photo-1574071318508-1cdbab80d002?w=600", 25, pizza);
            product(products, "Tomate italiano", "Tomates frescos selecionados - 500g",
                    "8.49", null, "https://images.unsplash.com/photo-1546094096-0df4bcaaa337?w=600", 60, marketStore);
            product(products, "Cesta da semana", "Frutas, verduras e legumes da estação",
                    "39.90", "49.90", "https://images.unsplash.com/photo-1610348725531-843dff563e2c?w=600", 30, marketStore);
            product(products, "Kit higiene", "Sabonete, creme dental e escova",
                    "24.90", null, "https://images.unsplash.com/photo-1608248543803-ba4f8c70ae0b?w=600", 20, pharmacyStore);
            product(products, "Cappuccino", "Cappuccino cremoso 300ml",
                    "12.90", null, "https://images.unsplash.com/photo-1570968915860-54d5c301fa9f?w=600", 35, cafeStore);
            product(products, "Brownie", "Brownie de chocolate",
                    "9.90", "13.90", "https://images.unsplash.com/photo-1606313564200-e75d5e30476c?w=600", 30, cafeStore);
            product(products, "Refrigerante 2L", "Refrigerante gelado sabor cola",
                    "9.99", "12.99", "https://images.unsplash.com/photo-1581006852262-e4307cf6283a?w=600", 40, drinksStore);
            product(products, "Suco natural 500ml", "Suco de laranja espremido na hora",
                    "11.90", null, "https://images.unsplash.com/photo-1600271886742-f049cd451bba?w=600", 30, drinksStore);
            product(products, "Cerveja lata 350ml", "Cerveja gelada lata pilsen",
                    "4.99", "6.99", "https://images.unsplash.com/photo-1516594915697-87eb3b1c14ea?w=600", 80, beerStore);
            product(products, "Combo gelo + cervejas", "Pack com 12 latas e gelo",
                    "54.90", "69.90", "https://images.unsplash.com/photo-1535958636474-b021ee887b13?w=600", 20, beerStore);
            product(products, "Burger duplo", "Dois hambúrgueres, queijo e batata",
                    "27.90", "32.90", "https://images.unsplash.com/photo-1550547660-d9450f859349?w=600", 35, snackStore);
            product(products, "Porção de onion rings", "Anéis de cebola crocantes",
                    "18.90", null, "https://images.unsplash.com/photo-1639024471283-03518883512d?w=600", 25, snackStore);
            product(products, "Marmita filé de frango", "Filé grelhado, arroz, feijão e salada",
                    "24.90", "29.90", "https://images.unsplash.com/photo-1547592180-85f173990554?w=600", 40, mealStore);
            product(products, "Marmita bife acebolado", "Bife acebolado, arroz, feijão e farofa",
                    "25.90", null, "https://images.unsplash.com/photo-1512621776951-a57141f2eefd?w=600", 35, mealStore);
            product(products, "Açaí 500ml", "Açaí cremoso com banana e granola",
                    "19.90", "24.90", "https://images.unsplash.com/photo-1590301157890-4810ed352733?w=600", 30, acaiStore);
            product(products, "Bowl vegetariano", "Quinoa, legumes assados e molho tahine",
                    "28.90", null, "https://images.unsplash.com/photo-1512621776951-a57141f2eefd?w=600", 25, healthyStore);
            product(products, "Combo sushi 20 peças", "Seleção de uramakis e niguiris",
                    "69.90", "79.90", "https://images.unsplash.com/photo-1579871494447-9811cf80d66c?w=600", 15, sushiStore);
            product(products, "Ração premium 3kg", "Ração completa para cães adultos",
                    "79.90", "99.90", "https://images.unsplash.com/photo-1589924691995-400dc9ecc119?w=600", 20, petStore);
            product(products, "Fone bluetooth", "Fone sem fio com estojo de carregamento",
                    "149.90", "199.90", "https://images.unsplash.com/photo-1590658268037-6bf12165a8df?w=600", 12, mallStore);
            product(products, "Kit limpeza", "Detergente, sabão e esponjas",
                    "34.90", "42.90", "https://images.unsplash.com/photo-1585421514738-01798e348b17?w=600", 30, wholesaleStore);
            product(products, "Sopa de legumes 1L", "Sopa cremosa de legumes da casa",
                    "21.90", null, "https://images.unsplash.com/photo-1547592166-23ac45744acd?w=600", 25, soupStore);

            coupon(coupons, "MARMITA5", "R$ 5 off em marmitas", "Digite o código na sacola e aproveite",
                    "5", "25", "Marmita", null);
            coupon(coupons, "MERCADO10", "R$ 10 off no mercado", "Cupom liberado a partir das 15h",
                    "10", "60", "Mercados", LocalTime.of(15, 0));
            coupon(coupons, "BEBIDA15", "R$ 15 off em bebidas", "Para levar gelada até você",
                    "15", "50", "Bebidas", null);
            coupon(coupons, "PET20", "R$ 20 off em Pet Shops", "Cuidados para o seu melhor amigo",
                    "20", "80", "Pet Shops", null);
            coupon(coupons, "ENTREGA10", "R$ 10 off no seu pedido", "Válido em todas as lojas",
                    "10", "50", null, null);

            promotion(promotions, "Você ganhou 2 meses de cupons!",
                    "Todos os dias novos cupons! Digite o código na sacola e aproveite.", "Cupons", "soft", 1);
            promotion(promotions, "BLACK FRIDAY",
                    "Ofertas por tempo limitado em lojas selecionadas.", "Até 50%", "dark", 2);
            promotion(promotions, "Entrega grátis",
                    "Peça em lojas selecionadas e pague zero entrega.", "Grátis", "team", 3);
        };
    }

    private Category category(CategoryRepository repository, String name, String emoji) {
        return repository.findByName(name).orElseGet(() -> repository.save(new Category(name, emoji)));
    }

    private Store store(StoreRepository repository, String name, String description, String imageUrl,
                        String deliveryFee, int deliveryMinutes, int deliveryMaxMinutes, double rating,
                        Category category, String offerLabel, String address, Double latitude, Double longitude) {
        Store existing = repository.findByName(name).orElse(null);
        if (existing != null) {
            // Lojas antigas criadas antes do tracking recebem endereço e coordenadas agora.
            boolean changed = false;
            if (existing.getAddress() == null || existing.getAddress().isBlank()) {
                existing.setAddress(address);
                changed = true;
            }
            if (existing.getLatitude() == null) {
                existing.setLatitude(latitude);
                changed = true;
            }
            if (existing.getLongitude() == null) {
                existing.setLongitude(longitude);
                changed = true;
            }
            return changed ? repository.save(existing) : existing;
        }
        return repository.save(new Store(name, description, imageUrl, new BigDecimal(deliveryFee),
                deliveryMinutes, deliveryMaxMinutes, rating, category, offerLabel,
                address, latitude, longitude));
    }

    private void courier(CourierRepository repository, String name, String vehicle, Double latitude, Double longitude) {
        Courier existing = repository.findByName(name).orElse(null);
        if (existing != null) {
            if (existing.getLatitude() == null) existing.setLatitude(latitude);
            if (existing.getLongitude() == null) existing.setLongitude(longitude);
            existing.setActive(true);
            repository.save(existing);
            return;
        }
        repository.save(new Courier(name, vehicle, latitude, longitude));
    }

    private void customer(CustomerRepository repository, String name, String email, String phone,
                          String address, Double latitude, Double longitude) {
        if (repository.existsByEmailIgnoreCase(email)) return;
        repository.save(new Customer(name, email.toLowerCase(), phone, address, latitude, longitude));
    }

    private void product(ProductRepository repository, String name, String description, String price,
                         String oldPrice, String imageUrl, int stock, Store store) {
        if (repository.existsByNameAndStoreId(name, store.getId())) {
            return;
        }
        repository.save(new Product(name, description, new BigDecimal(price),
                oldPrice == null ? null : new BigDecimal(oldPrice), imageUrl, stock, store));
    }

    private void coupon(CouponRepository repository, String code, String title, String description,
                        String discount, String minOrder, String scope, LocalTime releaseTime) {
        if (repository.existsByCodeIgnoreCase(code)) {
            return;
        }
        repository.save(new Coupon(code, title, description, new BigDecimal(discount),
                new BigDecimal(minOrder), scope, releaseTime));
    }

    private void promotion(PromotionRepository repository, String title, String subtitle,
                           String badge, String tone, int sortOrder) {
        if (repository.existsByTitle(title)) {
            return;
        }
        repository.save(new Promotion(title, subtitle, badge, tone, sortOrder));
    }
}
