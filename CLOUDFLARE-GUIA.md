# Colocar o SplashControll na Cloudflare — guia para a primeira vez

Posso executar a configuração e a publicação. A criação da conta, o início de sessão e a autorização da ferramenta Cloudflare ficam contigo. Não precisas de enviar palavras-passe, códigos ou chaves pelo chat.

## Recursos desta instalação

- Site publicado: https://splashcontroll-equipa.splashcontroll-team-portal.workers.dev
- HTTPS e `/health`: verificados com sucesso.
- A app já está configurada para este endereço; instala uma compilação nova.
- Worker: `splashcontroll-equipa`
- Base de dados D1: `splashcontroll-times`
- Identificadores da conta e da base: já guardados em `team-portal/wrangler.jsonc`.
- As três migrações da base de dados já foram aplicadas. Não é necessário repetir a criação da base.

Para atualizar o site no futuro, segue o passo 4. Os passos de criação seguintes servem de referência para uma instalação nova.

## 1. Criar conta ou entrar

1. Abre https://dash.cloudflare.com/ no navegador.
2. Se já tens conta, entra. Caso contrário, carrega em **Sign up**.
3. Escolhe o método de registo que preferires e conclui pessoalmente a aceitação dos termos e eventuais verificações.
4. Confirma o endereço de email se a Cloudflare o pedir.
5. Não precisas de comprar nem de adicionar um domínio para este projeto. Se aparecer um assistente para adicionar um domínio, podes sair desse assistente e voltar ao painel.
6. O objetivo é usar **Workers Free** e a base de dados **D1** dentro dos limites gratuitos. Não escolhas uma subscrição paga para seguir este guia.
7. Volta ao chat e escreve **Já entrei na Cloudflare**. Posso continuar a partir daqui.

## 2. Autorizar a publicação a partir deste computador

A ferramenta oficial chama-se **Wrangler** e já está instalada dentro de `team-portal`.

Se eu estiver a fazer a configuração, inicio o pedido de autorização. Abres a página que a Cloudflare apresentar, confirmas que estás na conta certa e autorizas a ferramenta. Faz essa confirmação pessoalmente no navegador.

Para fazer manualmente, abre um terminal na pasta `team-portal` e executa:

```powershell
node node_modules/wrangler/bin/wrangler.js login --scopes account:read user:read workers:write workers_scripts:write d1:write
node node_modules/wrangler/bin/wrangler.js whoami
```

O segundo comando deve indicar a tua conta. Não publiques o token nem partilhes ficheiros de sessão.

## 3. Criar a base de dados

No mesmo terminal:

```powershell
node node_modules/wrangler/bin/wrangler.js d1 create splashcontroll-times
```

A Cloudflare devolve um `database_id`. Esse identificador tem de ser copiado exatamente para a entrada da base de dados em `team-portal/wrangler.jsonc`:

```json
{
  "binding": "DB",
  "database_name": "splashcontroll-times",
  "database_id": "COLOCA_AQUI_O_ID_DEVOLVIDO_PELA_CLOUDFLARE",
  "migrations_dir": "drizzle"
}
```

A pasta `drizzle` já contém as tabelas necessárias para links, palavras-passe protegidas, sessões, grupos e atletas. Para as criar na base de dados remota:

```powershell
node node_modules/wrangler/bin/wrangler.js d1 migrations apply DB --remote
```

Confirma que o destino é a base acabada de criar. Não uses uma base de dados de outro projeto.

## 4. Construir, testar e publicar

Ainda em `team-portal`:

```powershell
node scripts/build.mjs
node --test tests/security.test.mjs
node scripts/validate-artifact.mjs
node node_modules/wrangler/bin/wrangler.js deploy --dry-run
node node_modules/wrangler/bin/wrangler.js deploy
```

A publicação usa o Worker `splashcontroll-equipa` e devolve o endereço real terminado em `workers.dev`. Se pedir um subdomínio gratuito, escolhe um nome disponível. Não é necessário comprar um domínio.

Guarda o endereço devolvido. Não inventes o endereço antes de o serviço o atribuir.

## 5. Verificar o site

- Abre o novo endereço no navegador: deve aparecer o SplashControll.
- Abre o novo endereço seguido de `/health`: deve aparecer `{"ok":true}`.
- Sem sessão de treinador, `/api/manage` deve recusar o acesso.
- Um link de consulta só pode devolver os tempos depois de introduzida a palavra-passe correta.

Posso fazer estas verificações e corrigir problemas antes de mudar a app para o novo serviço.

## 6. Ligar a app ao novo endereço

Só depois de confirmar a publicação:

1. No ficheiro `.env` da pasta principal do projeto, define `TEAM_SHARE_BASE_URL` com o endereço real devolvido pela Cloudflare.
2. Mantém as restantes configurações do Firebase.
3. Executa novamente a app no Android Studio ou gera e instala um novo APK. Mudar o ficheiro no computador não altera os APKs já instalados.
4. Na app, abre **Definições → Link da equipa / Partilhar tempos**.
5. Escolhe o grupo ou o atleta, define a palavra-passe e cria o link no novo serviço.
6. Partilha o novo link com os destinatários.

Os tempos originais continuam no Firebase. A nova base D1 começa vazia e recebe os tempos quando a app cria/sincroniza a nova partilha. Os links e as sessões do endereço anterior não passam automaticamente para o novo domínio. A migração pode ser feita sem desligar de imediato o site antigo.

## APK desta migração

O APK de teste usa o novo endereço Cloudflare. A versão de distribuição precisa da configuração da chave de assinatura (`storeFile` em `keystore.properties`), que não está disponível neste projeto. Não foi criada uma chave nova nem alterada a assinatura de distribuição.

## Custos e limites

O plano gratuito tem limites de pedidos, processamento e base de dados. A configuração preparada não ativa uma subscrição paga. Antes de publicar, confirma no painel que a conta está no plano gratuito.

## Documentação oficial

- Cloudflare D1: https://developers.cloudflare.com/d1/get-started/
- Endereço workers.dev: https://developers.cloudflare.com/workers/configuration/routing/workers-dev/
- Migrações D1: https://developers.cloudflare.com/d1/reference/migrations/
- Planos Workers: https://developers.cloudflare.com/workers/platform/pricing/
