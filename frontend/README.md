# Frontend

Frontend da aplicação Loja de Carro, desenvolvido com Angular 20. Para instruções de execução do
backend, banco de dados e ambiente completo, consulte o [README principal](../README.md).

## Pré-requisitos

- Node.js 20 ou superior e npm
- Google Chrome ou Chromium para executar os testes

## Instalar dependências

No PowerShell, nesta pasta:

```powershell
npm ci
```

## Executar a aplicação

```powershell
npm start
```

A aplicação fica disponível em `http://localhost:4200`. O servidor de desenvolvimento encaminha as
requisições da API para `http://localhost:8080`; inicie o backend antes de testar funcionalidades que
dependem da API.

## Executar testes unitários

Para executar os testes Angular em Chrome sem abrir uma janela e gerar cobertura:

```powershell
npm test -- --watch=false --browsers=ChromeHeadless --code-coverage
```

Se o Chrome/Chromium não estiver no caminho padrão, configure `CHROME_BIN` com o caminho completo
para o executável antes do comando. Os resultados de cobertura ficam em `coverage/`.

## Testes end-to-end

Os testes de navegador usam Selenium WebDriver em um projeto Maven separado, pois precisam da
aplicação e do backend em execução. Consulte as instruções de configuração e execução da suíte no
[README principal](../README.md#testes-de-navegador-com-selenium).
