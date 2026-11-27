# EntregaJá API

API REST para um marketplace local de entregas, construída com Java 21, Spring Boot 3.5, Spring Data JPA e PostgreSQL.

## Requisitos
- JDK 21

O Maven não precisa estar instalado: o projeto já inclui o Maven Wrapper (`mvnw` no Linux/macOS e `mvnw.cmd` no Windows). Na primeira execução ele baixa automaticamente o Maven 3.10.0 para `~/.m2/wrapper` e usa o JDK encontrado no `JAVA_HOME` ou no `PATH`.

## Executar localmente (sem Docker)
1. Na pasta `entrega-backend`, execute `run-api.bat` (Windows). O script:
   - sobe a API com o perfil `dev` (H2 em arquivo);
   - sobe o front-end que está em `../entrega-ja-frontend/entrega-frontend` com `npm run dev` (na primeira vez roda `npm install`);
   - abre o navegador em `http://localhost:5173` quando o front-end responde.
   Use `Ctrl+C` para encerrar API e front-end juntos.
2. Sem o script (Linux/macOS), rode `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev` na API e `npm run dev` na pasta do front-end.
3. A API fica em `http://localhost:8080` e o front-end em `http://localhost:5173`.
4. Verifique `http://localhost:8080/api/health`.

O perfil `dev` usa o H2 em arquivo (`./data/entregaja.mv.db`), com o dialeto PostgreSQL. Os dados continuam disponíveis entre execuções; para começar do zero, pare a API e apague a pasta `data`. Com a API rodando, o console do H2 fica em `http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:file:./data/entregaja`, usuário `sa`, senha vazia).

## Executar com PostgreSQL (Docker)
O projeto continua pronto para PostgreSQL 17. Se você tiver Docker disponível:
1. Suba o banco: `docker compose up -d`.
2. Inicie a API no perfil padrão: `.\mvnw.cmd spring-boot:run` (Windows) ou `./mvnw spring-boot:run` (Linux/macOS).

Na primeira execução, o `DataSeeder` cadastra categorias, lojas e produtos demonstrativos, tanto no H2 quanto no PostgreSQL. O banco usa `ddl-auto=update` apenas para facilitar o protótipo; para produção, substitua por migrações versionadas do Flyway e `ddl-auto=validate`.

## Endpoints
| Método | Rota | Função |
|---|---|---|
| GET | `/api/health` | Verifica a API |
| GET | `/api/categories` | Lista categorias |
| GET | `/api/stores` | Lista lojas; aceita `?categoryId=1` |
| GET | `/api/stores/{id}` | Detalha uma loja |
| GET | `/api/products` | Lista produtos; aceita `?storeId=1` ou `?search=burger` |
| GET | `/api/coupons` | Lista cupons ativos já liberados |
| GET | `/api/promotions` | Lista banners promocionais ativos |
| POST | `/api/orders` | Cria pedido, aplica cupom e baixa estoque em transação |
| GET | `/api/orders?email=...` | Consulta pedidos pelo e-mail |
| GET | `/api/orders/{id}` | Consulta um pedido |
| POST | `/api/auth/register` | Cria uma conta (nome, e-mail e senha) |
| POST | `/api/auth/login` | Entra com e-mail e senha |
| GET | `/api/auth/me` | Retorna nome, e-mail, endereço e telefone do perfil |
| PUT | `/api/auth/me` | Atualiza nome, endereço e telefone do perfil |

### Autenticação
As senhas são armazenadas com hash BCrypt. O login retorna um token de sessão assinado (HMAC-SHA256) válido por 7 dias, usado no cabeçalho `Authorization: Bearer <token>`. Defina `AUTH_SECRET` em produção; o valor padrão serve apenas para desenvolvimento.

### Cupons
O campo opcional `couponCode` é validado no servidor: código ativo, horário de liberação, valor mínimo do pedido e categoria elegível. O desconto nunca supera o subtotal e é registrado no pedido junto com o código usado.

### Exemplo de criação de pedido
```json
{
  "customerName": "Ana Silva",
  "customerEmail": "ana@example.com",
  "deliveryAddress": "Rua das Flores, 100, Centro",
  "couponCode": "ENTREGA10",
  "items": [{"productId": 1, "quantity": 2}]
}
```

Regras já implementadas: validação de dados, quantidade máxima por item, verificação de disponibilidade/estoque, baixa transacional do estoque, restrição de um pedido conter produtos de uma única loja e aplicação de cupom com validação no servidor.

## Variáveis de ambiente
- `DB_URL` (padrão `jdbc:postgresql://localhost:5432/entregaja`)
- `DB_USERNAME` (padrão `entregaja`)
- `DB_PASSWORD` (padrão `entregaja_dev`)

As credenciais padrão são exclusivamente locais/de demonstração. Não as reutilize em produção.

## Limitações e próximos passos antes de produção
Este pacote é um MVP acadêmico/funcional, não um serviço pronto para receber pagamentos reais. Ainda precisam ser implementados: autorização por papéis, isolamento dos pedidos por usuário autenticado, painel de lojista/entregador, transições de status autorizadas, gateway de pagamento, cálculo de frete por distância, endereço geocodificado, rastreamento GPS, notificações, rate limiting, logs/auditoria, testes de integração, migrações Flyway e configuração de secrets/HTTPS. A autenticação básica já existe (cadastro/login/perfil com token assinado). O status inicial do pedido é `RECEIVED`; não há endpoint público para alterá-lo deliberadamente.
