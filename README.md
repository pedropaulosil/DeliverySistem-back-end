# EntregaJá API

API REST do marketplace de entregas **entrega já**: catálogo, cupons, checkout com **PIX (Mercado Pago)**, rastreio com posição do entregador e previsão de entrega. Java 21, Spring Boot 3.5, JPA, Flyway, PostgreSQL (H2 no perfil `dev`).

## Executar

### Local (sem Docker)
1. `run-api.bat` (Windows) sobe a API com o perfil `dev` e o front-end em `../entrega-ja-frontend/entrega-frontend`.
2. Ou manualmente:
   ```powershell
   .\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev
   ```
   No front-end: `npm run dev` (Vite em `http://localhost:5173`).
3. API: `http://localhost:8080/api/health`. Console H2: `/h2-console` (`jdbc:h2:file:./data/entregaja`, usuário `sa`, senha vazia).

O perfil `dev` usa H2 em arquivo, Flyway desligado e `ddl-auto: create-drop`: o schema é recriado e o seed idempotente roda a cada subida, garantindo estoque cheio e nenhum `CHECK`/índice antigo. Os dados de demonstração são descartados quando a API encerra.

### Testes
```powershell
.\mvnw.cmd test
```
Os testes de integração cobrem checkout PIX, aprovação mock, início da entrega, evolução da rota, autorização por conta/token de visitante e assinatura do webhook. `PostgresSchemaTest` sobe um PostgreSQL real (binário embarcado, sem Docker), aplica `V1`/`V2` com Flyway e confirma o `ddl-auto: validate` do JPA mais o seed determinístico.

### PostgreSQL (perfil padrão)
O `application.yml` usa Flyway + `ddl-auto: validate`. As migrações `V1__schema.sql` e `V2__seed.sql` criam o schema completo e um seed determinístico de categorias, lojas com endereço/coordenadas, entregadores e clientes nomeados. O `DataSeeder` complementa produtos, cupons e banners de forma idempotente.

```sql
CREATE DATABASE entregaja;
-- O usuário dono executa o Flyway; a aplicação em produção deve usar entrega_app.
CREATE ROLE entregaja LOGIN PASSWORD '...';
ALTER ROLE entrega_app LOGIN PASSWORD '...';
ALTER ROLE entrega_readonly LOGIN PASSWORD '...';
```

## Pagamento

- `PAYMENT_PROVIDER=mock` (padrão): gateway local funcional que gera QR/copia-e-cola PIX e permite aprovação manual via `POST /api/orders/{id}/payment/mock-approve` (somente com `ALLOW_MOCK_APPROVAL=true`).
- `PAYMENT_PROVIDER=mercadopago`: usa `POST /v1/payments` com `payment_method_id=pix`, `X-Idempotency-Key` e `notification_url`. Configure:
  - `MERCADOPAGO_ACCESS_TOKEN`
  - `MERCADOPAGO_WEBHOOK_SECRET`
  - `MERCADOPAGO_NOTIFICATION_URL`

O pedido nasce em `AWAITING_PAYMENT`. A confirmação (**webhook assinado** ou consulta via polling) muda o pedido para `CONFIRMED`, cria a `Delivery` e inicia a simulação da rota. Nenhum número de cartão, CVV ou token de cartão é gravado: apenas referência do provider, status, valor, QR e chave de idempotência. O webhook valida `X-Signature` (`ts`, `v1`) com HMAC-SHA256 e tolerância de 5 minutos.

## Rastreio e localização

- CEP: `GET /api/address/cep/{cep}` usa ViaCEP + Nominatim, com fallback determinístico offline (`estimated=true`).
- O checkout aceita `deliveryLatitude`/`deliveryLongitude`; sem eles, o endereço é geocodificado.
- `GET /api/orders/{id}/tracking` devolve status, progresso (0–100), ETA, distância, pontos da loja/cliente, posição atual e histórico do entregador (`trail`). O mini mapa no front-end desenha esse trajeto em SVG, sem depender de tiles externos.

## Segurança do schema

- Senhas com BCrypt (`password_hash`); tabela `payments` sem dados de cartão.
- Token de rastreio de 256 bits enviado uma única vez ao cliente; no banco fica só o SHA-256 (`tracking_token_hash`).
- Chave de idempotência única por cobrança e `provider_payment_id` único.
- Papéis `entrega_app` (DML) e `entrega_readonly` (SELECT, sem `password_hash`); permissões padrão para tabelas futuras.
- RLS habilitado em `customers`, `customer_orders`, `payments` e `deliveries`, com policies por `app.user_email` / `app.tracking_hash`.
- Trilha de auditoria: trigger registra transições de status em `audit_log`.
- Em produção, use `DB_USERNAME=entrega_app` e defina as variáveis de sessão por requisição para aplicar o RLS por cliente; sem elas, as policies mantêm o fluxo de demonstração funcional.

## Endpoints

| Método | Rota | Função |
|---|---|---|
| GET | `/api/health` | Health check |
| GET | `/api/categories`, `/api/stores`, `/api/products`, `/api/coupons`, `/api/promotions` | Catálogo |
| GET | `/api/address/cep/{cep}` | Endereço + coordenadas |
| POST | `/api/orders` | Checkout: cria pedido + cobrança PIX e devolve `trackingToken` |
| GET | `/api/orders?email=...` | Histórico (exige Bearer do mesmo e-mail) |
| GET | `/api/orders/{id}` | Detalhe (Bearer do dono ou `X-Tracking-Token`) |
| GET | `/api/orders/{id}/payment` | Estado do pagamento |
| POST | `/api/orders/{id}/payment/refresh` | Consulta o provider |
| POST | `/api/orders/{id}/payment/mock-approve` | Aprovação manual (dev) |
| GET | `/api/orders/{id}/tracking` | Posição do motoboy, progresso e ETA |
| POST | `/api/payments/webhook/mercadopago` | Webhook assinado |
| POST | `/api/auth/register`, `/api/auth/login` | Conta e sessão |
| GET/PUT | `/api/auth/me` | Perfil |

### Exemplo de checkout

```json
{
  "customerName": "Ana Beatriz Souza",
  "customerEmail": "ana@example.com",
  "deliveryAddress": "Rua Augusta, 900 - Consolação, São Paulo/SP",
  "deliveryLatitude": -23.5520,
  "deliveryLongitude": -46.6610,
  "requestId": "uuid-gerado-pelo-cliente",
  "items": [{"productId": 1, "quantity": 2}]
}
```

Resposta: `{ "order": {...}, "trackingToken": "...", "payment": {...} }`. Guarde o `trackingToken` no navegador: ele é a única forma de um visitante acompanhar o pedido sem conta.

## Variáveis de ambiente

Veja `.env.example`. Resumo: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `AUTH_SECRET`, `PAYMENT_PROVIDER`, `ALLOW_MOCK_APPROVAL`, `MERCADOPAGO_ACCESS_TOKEN`, `MERCADOPAGO_WEBHOOK_SECRET`, `MERCADOPAGO_NOTIFICATION_URL`, `TRACKING_SIMULATION_SECONDS`, `TRACKING_TICK_MS`.

Valores padrão são apenas locais. Nunca reutilize segredos de desenvolvimento em produção.
