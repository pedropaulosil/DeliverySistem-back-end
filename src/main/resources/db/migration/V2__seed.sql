-- Carga base do schema PostgreSQL. O DataSeeder completa produtos, cupons e banners.
-- IDs explícitos mantêm o seed determinístico; as sequences são ajustadas ao final.

INSERT INTO categories (id, name, emoji) VALUES
    (1, 'Restaurantes', '🍔'), (2, 'Mercados', '🛒'), (3, 'Farmácias', '💊'),
    (4, 'Bebidas', '🧃'), (5, 'Conveniência', '🏪'), (6, 'Lanches', '🍟'),
    (7, 'Marmita', '🍱'), (8, 'Doces & Bolos', '🍰'), (9, 'Açaí', '🫐'),
    (10, 'Saudável', '🥗'), (11, 'Japonesa', '🍣'), (12, 'Italiana', '🍝'),
    (13, 'Pet Shops', '🐾'), (14, 'Shopping', '🛍️'), (15, 'Atacados', '📦'),
    (16, 'Sopas & Caldos', '🍲'), (17, 'Cervejas', '🍺')
ON CONFLICT (id) DO NOTHING;

INSERT INTO stores (id, name, description, image_url, delivery_fee, delivery_minutes,
                    delivery_max_minutes, rating, category_id, offer_label, address, latitude, longitude) VALUES
    (1,  'Burguer da Vila', 'Hambúrgueres artesanais e acompanhamentos',
         'https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=900', 5.90, 30, 40, 4.8, 1,  'R$ 5 off',       'Rua Augusta, 1200 - Consolação, São Paulo/SP', -23.5561, -46.6613),
    (2,  'Forno & Massa', 'Pizzas e massas preparadas na hora',
         'https://images.unsplash.com/photo-1513104890138-7c749659a591?w=900', 7.50, 40, 50, 4.7, 12, NULL,            'Rua Harmonia, 860 - Vila Madalena, São Paulo/SP', -23.5544, -46.6912),
    (3,  'Mercadinho Central', 'Itens essenciais para o dia a dia',
         'https://images.unsplash.com/photo-1542838132-92c53300491e?w=900', 0.00, 20, 30, 4.6, 2,  'Entrega grátis', 'Rua da Consolação, 2200 - Jardins, São Paulo/SP', -23.5662, -46.6686),
    (4,  'Bem-Estar Farmácia', 'Cuidados pessoais e higiene',
         'https://images.unsplash.com/photo-1601600576337-c1d8a0d1373c?w=900', 6.00, 25, 35, 4.8, 3,  NULL,            'Av. Paulista, 900 - Bela Vista, São Paulo/SP', -23.5625, -46.6515),
    (5,  'Café do Pátio', 'Cafés, doces e pães fresquinhos',
         'https://images.unsplash.com/photo-1445116572660-236099ec97a0?w=900', 4.90, 15, 25, 4.9, 8,  NULL,            'Rua Fradique Coutinho, 500 - Pinheiros, São Paulo/SP', -23.5620, -46.6850),
    (6,  'Bebidas da Esquina', 'Refrigerantes, sucos e gelados',
         'https://images.unsplash.com/photo-1544145945-f90425340c7e?w=900', 0.00, 20, 30, 4.7, 4,  'Bebida gelada',  'Rua Teodoro Sampaio, 700 - Pinheiros, São Paulo/SP', -23.5602, -46.6785),
    (7,  'Gelada Express', 'Cervejas geladas e gelo',
         'https://images.unsplash.com/photo-1516594915697-87eb3b1c14ea?w=900', 5.00, 25, 35, 4.6, 17, 'Em 30 min',      'Av. Rebouças, 1800 - Pinheiros, São Paulo/SP', -23.5660, -46.6805),
    (8,  'Lanche da Vila', 'Salgados, burgers e batatas crocantes',
         'https://images.unsplash.com/photo-1550547660-d9450f859349?w=900', 4.50, 25, 35, 4.7, 6,  'R$ 5 off',       'Rua Girassol, 300 - Vila Madalena, São Paulo/SP', -23.5518, -46.6890),
    (9,  'Marmita Mil Grau', 'Pratos prontos, grelhados e saladas',
         'https://images.unsplash.com/photo-1547592180-85f173990554?w=900', 0.00, 35, 45, 4.8, 7,  'R$ 5 off',       'Rua Bela Cintra, 1400 - Consolação, São Paulo/SP', -23.5595, -46.6630),
    (10, 'Açaí da Praça', 'Açaí, sorvetes e complementos',
         'https://images.unsplash.com/photo-1590301157890-4810ed352733?w=900', 4.00, 20, 30, 4.8, 9,  NULL,            'Praça Victor Civita - Pinheiros, São Paulo/SP', -23.5520, -46.7040),
    (11, 'Verde & Leve', 'Saladas, bowls e opções vegetarianas',
         'https://images.unsplash.com/photo-1512621776951-a57141f2eefd?w=900', 7.00, 30, 40, 4.7, 10, NULL,            'Rua dos Pinheiros, 900 - Pinheiros, São Paulo/SP', -23.5650, -46.6880),
    (12, 'Sushi Kami', 'Sushis, sashimis e combinados',
         'https://images.unsplash.com/photo-1579871494447-9811cf80d66c?w=900', 8.90, 45, 60, 4.9, 11, NULL,            'Rua Oscar Freire, 1200 - Jardins, São Paulo/SP', -23.5680, -46.6720),
    (13, 'Pet Amigo', 'Ração, brinquedos e cuidados para pets',
         'https://images.unsplash.com/photo-1589924691995-400dc9ecc119?w=900', 8.00, 40, 55, 4.6, 13, '30% off',       'Rua Capote Valente, 500 - Pinheiros, São Paulo/SP', -23.5615, -46.6770),
    (14, 'Shopping Center', 'Moda, eletrônicos e utilidades',
         'https://images.unsplash.com/photo-1519567241046-7f570eee3ce6?w=900', 10.00, 60, 80, 4.5, 14, 'R$ 10 off',      'Av. Paulista, 1578 - Bela Vista, São Paulo/SP', -23.5670, -46.6480),
    (15, 'Atacadista Express', 'Compras em quantidade para casa e negócio',
         'https://images.unsplash.com/photo-1601599963565-b7f49edd1bd2?w=900', 9.90, 60, 90, 4.5, 15, 'R$ 10 off',      'Rua Pio XI, 1500 - Vila Yara, São Paulo/SP', -23.5365, -46.7150),
    (16, 'Sopa da Vovó', 'Sopas e caldos fresquinhos',
         'https://images.unsplash.com/photo-1547592166-23ac45744acd?w=900', 5.50, 25, 35, 4.7, 16, NULL,            'Rua Cardoso de Almeida, 800 - Perdizes, São Paulo/SP', -23.5340, -46.6800)
ON CONFLICT (id) DO NOTHING;

INSERT INTO couriers (id, name, vehicle, active, latitude, longitude) VALUES
    (1, 'Rafael Nunes',  'Moto', true, -23.5550, -46.6650),
    (2, 'Juliana Prado', 'Moto', true, -23.5660, -46.6890),
    (3, 'Diego Martins', 'Moto', true, -23.5410, -46.7020)
ON CONFLICT (id) DO NOTHING;

INSERT INTO customers (id, name, email, phone, address, latitude, longitude) VALUES
    (1, 'Ana Beatriz Souza',   'ana.souza@exemplo.com',   '(11) 98888-1001', 'Rua Augusta, 900 - Consolação, São Paulo/SP',        -23.5520, -46.6610),
    (2, 'Bruno Henrique Lima', 'bruno.lima@exemplo.com',  '(11) 98888-2002', 'Rua Fradique Coutinho, 300 - Pinheiros, São Paulo/SP', -23.5590, -46.6860),
    (3, 'Carla Ferreira Mendes','carla.mendes@exemplo.com','(11) 98888-3003', 'Av. Paulista, 1100 - Bela Vista, São Paulo/SP',      -23.5635, -46.6540)
ON CONFLICT (id) DO NOTHING;

SELECT setval(pg_get_serial_sequence('categories', 'id'), (SELECT max(id) FROM categories));
SELECT setval(pg_get_serial_sequence('stores', 'id'), (SELECT max(id) FROM stores));
SELECT setval(pg_get_serial_sequence('couriers', 'id'), (SELECT max(id) FROM couriers));
SELECT setval(pg_get_serial_sequence('customers', 'id'), (SELECT max(id) FROM customers));
