# TSI Loja de Carro

Sistema web para consulta e gerenciamento de veículos, cadastro de usuários, controle de permissões e agendamento de test drives.

O sistema possui perfis de usuário e administrador. Usuários comuns podem manter seus dados, cadastrar veículos associados à própria conta e agendar test drives. Administradores podem gerenciar usuários, veículos, agendamentos e logs.

## Como rodar o projeto

### Sem Docker

Pré-requisitos:

- Java 25
- Maven 3.9+ ou o Maven Wrapper incluído
- Node.js 20+ e npm
- MySQL 8

#### 1. Criar o banco

```sql
CREATE DATABASE carros CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Para desenvolvimento, o MySQL deve estar disponível em `localhost:3306` com o usuário `root`
e a senha `root`.

#### 2. Executar o backend

Na raiz do projeto:

```powershell
$env:SERVER = "dev"
.\mvnw.cmd spring-boot:run
```

Backend:

```text
http://localhost:8080
```

#### 3. Executar o frontend separadamente

Em outro terminal:

```powershell
cd frontend
npm install
npm start
```

Frontend:

```text
http://localhost:4200
```

O Angular encaminha `/usuario`, `/carro`, `/agendamento`, `/log` e `/uploads` para `http://localhost:8080`.

#### Executar frontend integrado ao backend

```powershell
cd frontend
npm install
npm run build
cd ..
$env:SERVER = "dev"
.\mvnw.cmd spring-boot:run
```

Acesse `http://localhost:8080`. Os arquivos Angular são gerados em `src/main/resources/static`.

### Com Docker

Pré-requisitos:

- Docker Desktop
- Docker Compose

Na raiz do projeto, defina uma senha forte para o administrador inicial antes da primeira subida do Compose.

No PowerShell:

```powershell
$env:ADMIN_PASSWORD = Read-Host "Senha forte para adm@gmail.com (mínimo 12 caracteres)"
docker compose up --build -d
```

No Git Bash:

```bash
read -rsp "Senha forte para adm@gmail.com (mínimo 12 caracteres): " ADMIN_PASSWORD
echo
export ADMIN_PASSWORD
docker compose up --build -d
```

O Compose cria `adm@gmail.com` com papel `ADMIN` na primeira inicialização, usando o valor informado em `ADMIN_PASSWORD`. A senha deve ter pelo menos 12 caracteres.

Se `adm@gmail.com` já existir no banco, o bootstrap ignora `ADMIN_PASSWORD` e não altera a conta nem redefine a senha. Nesse caso, o valor da senha pode ser omitido em novas inicializações.

Para subir o Compose quando o banco já existir, no PowerShell ou no Git Bash:

```bash
docker compose up --build -d
```

Para remover os dados locais e recriar o banco e o usuário administrador:

```powershell
$env:ADMIN_PASSWORD = Read-Host "Nova senha do administrador (mínimo 12 caracteres)"
docker compose down -v
docker compose up --build -d
```

O comando `docker compose down -v` apaga também os dados do MySQL e as imagens enviadas.

A aplicação estará disponível em:

```text
http://localhost:8080
```

O Compose cria o banco `Jhonata_banco` e o usuário `aluno` com a senha `12345`.

Para encerrar:

```powershell
docker compose down
```

Os dados do MySQL e das imagens enviadas são mantidos nos volumes `mysql_data` e `app_uploads`.

## Tecnologias utilizadas

- Java 25
- Spring Boot 3.5.7
- Spring AMQP / RabbitMQ
- Spring Web
- Spring Data JPA / Hibernate
- Maven
- MySQL 8
- H2 para testes
- Angular 20
- TypeScript
- RxJS
- Docker e Docker Compose
- Springdoc OpenAPI

## Arquitetura da aplicação

```mermaid
flowchart LR
    Browser[Navegador] --> Angular[Frontend Angular]
    Angular -->|HTTP REST| Controller[Controllers Spring]
    Angular -->|Integração opcional| Static[Arquivos Angular integrados]
    Static --> Controller
    Controller --> Service[Services]
    Service --> Repository[Repositories JPA]
    Repository --> MySQL[(MySQL)]
    Service --> Uploads[(Pasta de uploads)]
```

A aplicação segue uma arquitetura em camadas:

- `controllers`: recebe e valida as requisições REST.
- `services`: implementa regras de negócio e controle de sessão.
- `repositories`: realiza o acesso aos dados com Spring Data JPA.
- `model`: representa entidades e enumerações persistidas.
- `frontend`: interface Angular e chamada dos endpoints REST.

## Executar o backend

### Perfil de desenvolvimento

```powershell
$env:SERVER = "dev"
.\mvnw.cmd spring-boot:run
```

### Perfil de produção local ou via JVM

```powershell
$env:SERVER = "prod"
.\mvnw.cmd spring-boot:run
```

O Maven Wrapper pode ser substituído por `mvn` caso o Maven já esteja instalado.

## Gerar os pacotes para entrega

Na raiz do projeto, gere o frontend Angular e o JAR executável do backend:

```powershell
Push-Location .\frontend
npm ci
npm run build
Compress-Archive -Path ..\src\main\resources\static\* -DestinationPath .\dist\frontend.zip -Force
Pop-Location
.\mvnw.cmd package
```

Os arquivos gerados são `target\LojaCarro-0.0.1-SNAPSHOT.jar` e `frontend\dist\frontend.zip`. O JAR inclui os arquivos compilados do frontend e usa o perfil `prod` por padrão, com `localhost:3306/jhonata_banco` e o usuário `aluno`/senha `12345`. O schema precisa existir antes da execução. Para desenvolvimento, inicie com `SERVER=dev`.

## Executar o frontend

```powershell
cd frontend
npm install
npm start
```

Para gerar o build de produção integrado ao backend:

```powershell
cd frontend
npm run build
```

## Configuração do banco de dados

O perfil `dev` usa a configuração local:

| Configuração | Valor |
|---|---|
| Host | `localhost` |
| Porta | `3306` |
| Banco | `carros` |
| Usuário | `root` |
| Senha | `root` |

A configuração fica em [application-dev.properties](src/main/resources/application-dev.properties). O Hibernate utiliza `ddl-auto=update`, criando ou atualizando as tabelas automaticamente.

O perfil `prod`, usado por padrão pelo JAR, conecta a `localhost:3306/jhonata_banco` com usuário `aluno` e senha `12345`; a configuração fica em [application-prod.properties](src/main/resources/application-prod.properties). O schema deve existir antes de iniciar a aplicação, pois o Hibernate cria/atualiza tabelas, mas não cria o banco.

No Docker Compose, o MySQL é publicado na porta `3306` e usa o banco `Jhonata_banco`, usuário `aluno` e senha `12345`.

Os eventos de auditoria também são publicados na fila durável `lojacarro.logs` do RabbitMQ em `18.231.139.24:5672`, usando TLS. A mensagem contém somente `acao`, `entidade` e `dataHora`; não inclui descrição, identificadores, nome ou e-mail. A gravação existente no banco e no arquivo de log permanece inalterada. Se a publicação falhar, a aplicação registra o erro localmente sem interromper a operação.

Configure `RABBITMQ_PASSWORD` no ambiente antes de iniciar a aplicação ou executar `docker compose up --build`; não salve a senha no repositório. O listener TLS pode usar uma porta diferente: ajuste `RABBITMQ_PORT` conforme a configuração do broker (a porta TLS padrão é normalmente `5671`). Verifique também se o broker aceita conexões TLS nessa porta e se o firewall permite o acesso.

Os testes usam H2 em memória e não alteram o banco MySQL. A configuração está em [application.properties](src/test/resources/application.properties).

## Variáveis de ambiente necessárias

| Variável | Finalidade | Padrão |
|---|---|---|
| `SERVER` | Perfil Spring: `dev` ou `prod` | `prod` |
| `UPLOADS_DIR` | Diretório de imagens dos veículos | `uploads` |
| `SPRING_DATASOURCE_URL` | URL JDBC do banco | Perfil de execução |
| `SPRING_DATASOURCE_USERNAME` | Usuário do banco | Perfil de execução |
| `SPRING_DATASOURCE_PASSWORD` | Senha do banco | Perfil de execução |
| `RABBITMQ_HOST` | Host do broker RabbitMQ | `18.231.139.24` |
| `RABBITMQ_PORT` | Porta AMQP/TLS do broker | `5672` |
| `RABBITMQ_USERNAME` | Usuário RabbitMQ | `2319` |
| `RABBITMQ_PASSWORD` | Senha RabbitMQ | Sem padrão; configure no ambiente |
| `RABBITMQ_VIRTUAL_HOST` | Virtual host RabbitMQ | `/` |
| `RABBITMQ_SSL_ENABLED` | Ativa TLS | `true` |
| `RABBITMQ_AUDIT_LOGS_QUEUE` | Fila de auditoria | `lojacarro.logs` |
| `RABBITMQ_AUDIT_LOGS_ENABLED` | Ativa publicação da auditoria | `true` |
| `ADMIN_BOOTSTRAP_ENABLED` | Ativa a criação inicial do administrador no Compose | `true` |
| `ADMIN_EMAIL` | E-mail do administrador inicial | `adm@gmail.com` |
| `ADMIN_PASSWORD` | Senha forte do administrador inicial (mín. 12 caracteres) | Obrigatória somente na criação da conta |

Exemplo PowerShell:

```powershell
$env:SERVER = "prod"
$env:SPRING_DATASOURCE_URL = "jdbc:mysql://localhost:3306/jhonata_banco?allowPublicKeyRetrieval=true"
$env:SPRING_DATASOURCE_USERNAME = "aluno"
$env:SPRING_DATASOURCE_PASSWORD = "12345"
$env:RABBITMQ_PASSWORD = "<senha do RabbitMQ>"
$env:UPLOADS_DIR = "uploads"
.\mvnw.cmd spring-boot:run
```

Não utilize senhas reais de produção neste repositório.

## Diagramas

### Diagrama entidade-relacionamento

```mermaid
erDiagram
    USUARIO ||--o{ CARRO : cadastra
    USUARIO ||--o{ AGENDAMENTO : realiza
    CARRO ||--o{ AGENDAMENTO : recebe
    USUARIO {
        bigint id PK
        varchar nome
        varchar email UK
        varchar senha
        datetime data_cadastro
        varchar papel
    }
    CARRO {
        bigint id PK
        varchar modelo
        integer ano
        double preco
        varchar imagem
        varchar status
        bigint usuario_id FK
    }
    AGENDAMENTO {
        bigint id PK
        bigint carro_id FK
        bigint cliente_id FK
        datetime data_hora
        datetime data_criacao
        varchar status
        varchar observacao
    }
    LOG_SISTEMA {
        bigint id PK
        datetime data_hora
        varchar acao
        varchar entidade
        varchar descricao
        varchar usuario
    }
```

`LogSistema` representa um histórico textual e não possui chave estrangeira para usuário, preservando o registro caso a conta seja excluída.

### Diagrama de arquitetura

```mermaid
flowchart TB
    subgraph Client[Cliente]
        UI[Angular 20]
    end

    subgraph Backend[Spring Boot]
        REST[Controllers REST]
        BL[Services]
        JPA[Spring Data JPA]
        Session[Gerenciador de sessão]
        REST --> BL
        BL --> JPA
        BL --> Session
    end

    subgraph Infrastructure[Infraestrutura]
        DB[(MySQL)]
        Files[(Uploads)]
        H2[(H2 em testes)]
    end

    UI -->|HTTP/JSON| REST
    JPA --> DB
    JPA -.->|Testes| H2
    BL --> Files
```

## Documentação da API REST

Com o backend em execução, a documentação interativa Swagger/OpenAPI está disponível em:

- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- Especificação OpenAPI: `http://localhost:8080/v3/api-docs`

Principais endpoints:

| Método | Caminho | Descrição |
|---|---|---|
| `POST` | `/usuario/salvar` | Criar usuário |
| `PUT` | `/usuario/{id}` | Atualizar usuário |
| `DELETE` | `/usuario/{id}` | Excluir usuário |
| `GET` | `/usuario/{id}` | Buscar usuário |
| `GET` | `/usuario/listarUsuarios` | Listar usuários |
| `POST` | `/usuario/login` | Autenticar usuário |
| `POST` | `/usuario/logout` | Encerrar sessão |
| `GET` | `/usuario/logado` | Consultar usuário da sessão |
| `POST` | `/carro/salvar` | Cadastrar veículo com imagem opcional |
| `PUT` | `/carro/{id}` | Atualizar veículo |
| `GET` | `/carro/meusCarros` | Listar veículos do usuário |
| `PUT` | `/carro/{id}/imagem` | Trocar imagem |
| `DELETE` | `/carro/{id}/imagem` | Remover imagem |
| `PUT` | `/carro/{id}/status` | Alterar status do veículo |
| `DELETE` | `/carro/{id}` | Excluir veículo |
| `GET` | `/carro/{id}` | Buscar veículo |
| `GET` | `/carro/listarCarros` | Listar veículos |
| `POST` | `/agendamento` | Criar agendamento |
| `GET` | `/agendamento/meus` | Listar agendamentos do cliente |
| `GET` | `/agendamento/disponibilidade` | Consultar horários disponíveis |
| `GET` | `/agendamento` | Listar agendamentos, com filtros opcionais |
| `PUT` | `/agendamento/{id}/cancelar` | Cancelar agendamento |
| `PUT` | `/agendamento/{id}/status` | Alterar status do agendamento |
| `GET` | `/log` | Listar logs do sistema |

## Executar os testes

### Testes backend

Os testes backend usam JUnit 5, Spring Boot Test, MockMvc e H2 em memória; não precisam de um
servidor MySQL nem da aplicação em execução. Execute na raiz do projeto:

```powershell
.\mvnw.cmd test
```

No Git Bash, use:

```bash
./mvnw test
```

O resultado dos testes e eventuais falhas ficam em `target/surefire-reports`. O relatório HTML do
JaCoCo é gerado automaticamente ao executar os testes:

```bash
./mvnw test
```

Relatório de cobertura: `target/site/jacoco/index.html`.

#### O que os testes backend verificam

A suíte possui 43 testes:

| Grupo | Testes | Cobertura |
|---|---:|---|
| `AgendamentoServiceTest` | 11 | Criação e validação de agendamentos, conflito de horário, limite de um agendamento ativo por veículo, disponibilidade, cancelamento e permissões do cliente. |
| `AgendamentoControllerTest` | 6 | Endpoints de agendamento, horários disponíveis, cancelamento que libera horário, concorrência, filtros e atualização de status pelo administrador. |
| `CarroUsuarioLogIntegracaoTest` | 10 | Cadastro e propriedade de veículos, upload e validação de imagens, permissões para fotos, exclusão de usuários com veículos, listagem pública e registros de log. |
| `UsuarioControllerTest` | 11 | CRUD de usuários, autenticação e sessão, permissões de usuário/admin, validações de e-mail e senha, exclusão e consulta de logs. |
| `SpaRoutingTest` | 5 | Encaminhamento das rotas do frontend para a aplicação Angular. |

### Testes frontend

No PowerShell, a partir da pasta `frontend`, instale as dependências (na primeira execução ou após
alteração do `package-lock.json`) e execute os testes em Chrome sem abrir uma janela:

```powershell
npm ci
npm test -- --watch=false --browsers=ChromeHeadless --code-coverage
```

O comando exige Google Chrome ou Chromium instalado. Se o navegador não estiver no caminho padrão,
configure `CHROME_BIN` com o caminho completo do executável antes de executar os testes. O relatório
HTML de cobertura é gerado em `frontend/coverage/`.

#### O que os testes frontend verificam

Os seis testes Angular cobrem:

- Login: validação de e-mail/senha inválidos e autenticação válida com navegação para a página inicial.
- Veículos: renderização dos veículos recebidos da API e filtragem por modelo.
- API: consulta pública de veículos e envio de credenciais no login, atualizando o usuário autenticado.
- Test drive: criação de agendamento para o horário selecionado.

Exemplo no PowerShell (ajuste o caminho se o Chrome estiver instalado em outro local):

```powershell
$env:CHROME_BIN = "C:\Program Files\Google\Chrome\Application\chrome.exe"
npm test -- --watch=false --browsers=ChromeHeadless --code-coverage
```

### Testes de navegador com Selenium

Os testes Selenium ficam no projeto Maven isolado `selenium-tests/` e não são executados junto com
os testes backend. A suíte tem quatro fluxos:

1. Login válido e navegação até a lista de veículos.
2. Agendamento em data futura e horário disponível, verificação em “Meus agendamentos” e cancelamento.
3. Rejeição de login com credenciais inválidas.
4. Bloqueio de um segundo agendamento ativo para o mesmo veículo e cancelamento, pela interface, da
   reserva usada nessa verificação.

Use uma conta descartável: os cenários cancelam as reservas usadas ou criadas para não deixar
agendamentos de teste ativos.

Pré-requisitos:

- Java e Maven disponíveis no `PATH`.
- Microsoft Edge instalado (padrão) ou Google Chrome.
- MySQL em execução e configurado para a aplicação.
- Uma conta descartável cadastrada e pelo menos um veículo `DISPONIVEL`.
- O Selenium Manager pode precisar de acesso à internet na primeira execução para obter o driver.

#### 1. Inicie a aplicação sem Docker

Na raiz do projeto, em um terminal separado, inicie o backend:

```powershell
$env:SERVER = "dev"
.\mvnw.cmd spring-boot:run
```

No Git Bash:

```bash
SERVER=dev ./mvnw spring-boot:run
```

O perfil de desenvolvimento usa `jdbc:mysql://localhost:3306/carros`, usuário `root` e senha
`root` por padrão. A aplicação deve responder em `http://localhost:8080`. Cadastre pela interface
uma conta descartável; não use credenciais de produção. O teste de agendamento procura horários
disponíveis nos próximos 14 dias.

#### 2. Execute o Selenium

Em outro terminal, na raiz do projeto, use uma das opções abaixo. Substitua os valores pelos da
conta descartável. Sem `selenium.headless=true`, o Edge abre visivelmente. A pausa padrão de 4
segundos entre etapas permite acompanhar o fluxo; ajuste `selenium.stepDelaySeconds` para mudar
essa pausa.

PowerShell:

```powershell
Set-Location .\selenium-tests
$env:SELENIUM_TEST_EMAIL = "email-da-conta-de-teste"
$env:SELENIUM_TEST_PASSWORD = "senha-da-conta-de-teste"
mvn test '-Dselenium.browser=edge' '-Dapp.baseUrl=http://localhost:8080' '-Dselenium.stepDelaySeconds=4'
Remove-Item Env:\SELENIUM_TEST_EMAIL, Env:\SELENIUM_TEST_PASSWORD
```

Git Bash:

```bash
cd selenium-tests
SELENIUM_TEST_EMAIL='email-da-conta-de-teste' SELENIUM_TEST_PASSWORD='senha-da-conta-de-teste' \
  mvn test '-Dselenium.browser=edge' '-Dapp.baseUrl=http://localhost:8080' '-Dselenium.stepDelaySeconds=4'
```

Para executar sem janela, adicione `'-Dselenium.headless=true'`; nesse modo, as pausas visuais não
são aplicadas. Para usar Chrome, troque `selenium.browser=edge` por `selenium.browser=chrome`.
Os relatórios ficam em `selenium-tests/target/`.

## Endereço da aplicação publicada

Nenhum endereço de publicação está configurado neste repositório. A URL oficial deverá ser preenchida após o deploy em ambiente de hospedagem.

Durante o desenvolvimento, os endereços são:

- Aplicação integrada: `http://localhost:8080`
- Frontend Angular separado: `http://localhost:4200`
- Swagger UI: `http://localhost:8080/swagger-ui/index.html`

## Credenciais de demonstração

As credenciais abaixo são fictícias e exclusivas para demonstração. Elas não são credenciais reais de produção e não devem ser usadas em ambientes reais.

| Perfil | E-mail | Senha |
|---|---|---|
| Administrador | `admin.demo@exemplo.local` | `Demo.Admin@2026` |
| Cliente | `cliente.demo@exemplo.local` | `Demo.Cliente@2026` |

Essas contas não são criadas automaticamente. Para utilizar o perfil administrador em um ambiente demonstrativo, crie a conta pela tela de cadastro e depois promova o usuário no MySQL:

```sql
UPDATE usuario SET papel = 'ADMIN'
WHERE email = 'admin.demo@exemplo.local';
```

Em seguida, faça login novamente. Contas públicas novas são criadas com o papel `USER`.
