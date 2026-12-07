# Opera Fácil · Levantamento da fila de cirurgias eletivas (CISBAF)

Versão web do formulário "Levantamento da fila de cirurgias eletivas do Programa Opera Fácil" (Planejamento 2027).
Cada município consorciado informa quantos pacientes aguardam cada procedimento dos editais (adultos e crianças),
outros procedimentos em fila e observações. A Diretoria Técnica vê as respostas, os totais e baixa o consolidado.

Feito a partir do sistema "Questionário às Secretarias Municipais de Saúde": mesma estrutura (link público por UUID,
rascunho salvo por parte com controle de versão, envio definitivo, área do admin com Excel e PDF).

- `QuestionarioBackEnd/`: Java 21, Spring Boot 4, JPA/MySQL, Springdoc. Porta **8083**.
- `QuestionarioFrontEnd/`: Next.js 16 (App Router), TypeScript, MUI. Porta **3003**. O navegador só fala com o Next
  (`/api/...`), que repassa ao Spring (BFF).

As portas e o banco (`opera_facil`) são diferentes dos do Questionário às Secretarias, para os dois rodarem juntos.

## As 5 partes

1. **Identificação do município:** município (lista configurável), data de referência da fila, fonte da informação,
   responsável, cargo, e-mail e telefone. Município, data e responsável são obrigatórios para enviar.
2. **Adultos:** 34 procedimentos do Opera Fácil Adulto (Edital nº 005/2025), só a quantidade é digitada.
3. **Crianças:** 12 procedimentos do Opera Fácil Pediátrico.
4. **Outros procedimentos em fila:** fora dos editais (entram na quantidade, não no valor).
5. **Observações.**

Depois vem a revisão com os totais (adultos, crianças, outros, total e valores) e o envio.

## Onde mudar o quê

| O quê | Onde |
|---|---|
| Procedimentos, códigos SIGTAP e valores dos editais | `QuestionarioBackEnd/.../domain/catalogo/Catalogo.java` (única fonte; o front lê pela API `/api/catalogo`) |
| Lista de municípios | variável `LEVANTAMENTO_MUNICIPIOS` (separados por vírgula); padrão em `LevantamentoProperties.java` |
| Título e chamada da capa; prazo e contato (opcionais, só aparecem se preenchidos) | variáveis `LEVANTAMENTO_*` (veja o `.env.example`) |
| Opções de "Fonte da informação" | enum `FonteInformacao.java` e `lib/rotulos.ts` (os dois) |

O mesmo SIGTAP pode existir nos dois editais com valores diferentes (ex.: postectomia), por isso cada edital tem a sua
tabela.

## Rodar em desenvolvimento

1. MySQL: use o do `docker-compose.yml` da raiz do IdeaProjects (`docker compose up -d mysql`, porta 3307). O banco
   `opera_facil` é criado sozinho.
2. Backend (**JDK 21**; com JDK 23+ o Lombok não roda sem configuração extra):

   ```bash
   cd QuestionarioBackEnd
   cp src/main/resources/application-dev.properties.example src/main/resources/application-dev.properties
   # edite o arquivo: senha do MySQL local, senha do admin e um segredo de JWT (openssl rand -base64 48)
   JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 mvn spring-boot:run
   JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 mvn test
   ```

3. Frontend (Node 22):

   ```bash
   cd QuestionarioFrontEnd
   cp .env.example .env
   npm install
   npm run dev
   ```

Abra `http://localhost:3003`. Admin: `http://localhost:3003/login`, com o e-mail e a senha que você pôs no seu
`application-dev.properties`. Esse arquivo fica fora do Git e da imagem Docker, e fora da produção o backend só aceita
conexão do próprio computador. Swagger (só em dev): `http://localhost:8083/swagger-ui/index.html`.

Implantação com Docker: veja [`DEPLOY.md`](DEPLOY.md).
