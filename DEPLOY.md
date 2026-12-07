# Implantação com Docker Hub

## 1. Construir e enviar as imagens (no seu computador)

```bash
docker login
export U=seu_usuario_no_docker_hub  TAG=1.0.0

# Se o seu computador não for x86_64 e o servidor for, acrescente --platform linux/amd64 nos dois builds.
docker build -t $U/opera-facil-backend:$TAG  -t $U/opera-facil-backend:latest  ./QuestionarioBackEnd
docker build -t $U/opera-facil-frontend:$TAG -t $U/opera-facil-frontend:latest ./QuestionarioFrontEnd

docker push $U/opera-facil-backend:$TAG  && docker push $U/opera-facil-backend:latest
docker push $U/opera-facil-frontend:$TAG && docker push $U/opera-facil-frontend:latest
```

Não há segredo dentro das imagens: tudo vem de variáveis de ambiente na hora de subir. Se o repositório do Docker Hub
for privado, rode `docker login` também no servidor.

## 2. Preparar o MySQL do servidor (uma vez)

```sql
CREATE DATABASE opera_facil CHARACTER SET utf8mb4;
CREATE USER 'opera_facil'@'%' IDENTIFIED BY 'troque-esta-senha';
GRANT ALL PRIVILEGES ON opera_facil.* TO 'opera_facil'@'%';
```

Para os contêineres alcançarem o MySQL do servidor:
- o MySQL precisa escutar além do `127.0.0.1` (`bind-address = 0.0.0.0`, ou ao menos o IP da ponte do Docker, em geral
  `172.17.0.1`);
- o usuário precisa poder entrar vindo da rede do Docker (`'%'`, como acima, ou `'opera_facil'@'172.%'`);
- o firewall deve deixar a rede do Docker acessar a porta 3306 (e continuar fechada para a internet).

Se preferir, aponte `DB_HOST` para o IP/nome do servidor de banco em vez de `host.docker.internal`.

## 3. Subir no servidor

```bash
mkdir -p ~/opera-facil && cd ~/opera-facil
# copie para cá: docker-compose.example.yml (como docker-compose.yml) e .env.docker.example (como .env)
cp docker-compose.example.yml docker-compose.yml
cp .env.docker.example .env && nano .env

docker compose pull
docker compose up -d
docker compose logs -f backend      # espere "Started QuestionarioApplication"
```

Abra `http://IP_DO_SERVIDOR:3003` (ou o endereço do seu proxy). As tabelas são criadas na primeira subida.

## 4. Pontos de atenção

- **HTTPS e login do admin:** com `COOKIE_SEGURO=true` o navegador só envia o cookie por HTTPS. Em HTTP puro, use
  `COOKIE_SEGURO=false`, ou (melhor) ponha um proxy reverso com certificado na frente do front e publique a porta como
  `127.0.0.1:3003:3003`.
- **Limites por IP (login e "Iniciar"):** o backend conta as tentativas pelo IP que o front repassa (o último do
  cabeçalho `X-Forwarded-For`). Com proxy reverso na frente, configure-o para acrescentar o IP do cliente
  (`proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;` no nginx). Sem proxy, quem acessa a porta 3003
  direto pode mandar um IP falso; por isso o login também tem um teto geral de erros. O limite de questionários
  iniciados por IP (20 por hora) muda com a variável `LIMITE_QUESTIONARIOS_POR_HORA`.
- **`PUBLIC_URL`** precisa ser exatamente o endereço digitado no navegador, senão o CORS do backend recusa chamadas.
- **Atualizar versão:** `docker compose pull && docker compose up -d` (use `TAG=1.0.1` no `.env` para fixar uma versão).
- **Backup:** faça dump do banco `opera_facil` do MySQL do servidor; os contêineres não guardam dados.
- **Capa e municípios:** mudou uma variável `LEVANTAMENTO_*` (prazo, contato, lista de municípios)? Edite o `.env` e
  rode `docker compose up -d` de novo.
- **Valores e procedimentos dos editais** ficam no código (`Catalogo.java`): mudar exige gerar e publicar nova imagem.
- **Junto com o Questionário às Secretarias no mesmo servidor:** este sistema usa outro banco (`opera_facil`) e outra
  porta (3003), então os dois convivem sem conflito.
