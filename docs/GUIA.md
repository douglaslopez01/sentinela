# Sentinela — guia completo de uso

> Visão geral do projeto, tecnologias e prints: veja o [README](../README.md).

Sistema em **Java** que monitora vagas de emprego sozinho e avisa quando aparece vaga nova.
Funciona de duas formas (use uma ou as duas):

| Versão | Como usa | Onde fica |
|---|---|---|
| 🌐 **Site** | Abre no navegador do celular ou de qualquer PC, com login e senha | Servidor gratuito na Oracle Cloud, buscando 24h. Guia: [`../web/deploy/GUIA-ORACLE.md`](../web/deploy/GUIA-ORACLE.md) |
| 📱 **App Android** | Instala o APK no celular | No próprio celular. Só ele lê os grupos do WhatsApp **automaticamente** |

| Aba | O que mostra |
|---|---|
| **Corumbá-MS** | Todas as vagas da **LHG Mining** e da **Vetorial** + qualquer vaga em Corumbá/Ladário publicada na Gupy ou no LinkedIn |
| **Dev Remoto** | Vagas **home office** de **desenvolvedor júnior, estágio ou trainee** (Gupy, LinkedIn, GitHub, Remotive) |
| **WhatsApp** | Vagas postadas nos **grupos de WhatsApp** que você escolher, em texto **ou print** (o app lê o texto da imagem) |
| Favoritas | Vagas que você marcou com ★ |
| Mais sites | Atalhos com a busca pronta no Glassdoor, Indeed, Catho, InfoJobs, Vagas.com, BNE, Funtrab, Programathor, GeekHunter, CIEE, Nube… |

---

## 📲 Instalar no celular

1. Copie o arquivo **`instalador/Sentinela-1.1.2.apk`** para o celular
   (cabo USB, Google Drive, WhatsApp "mensagem para mim"…).
2. No celular, toque no arquivo. O Android vai pedir para **permitir instalar apps
   desta fonte**: permita (só para o app que você usou para abrir o arquivo).
3. Abra o **Sentinela** e aceite a permissão de **notificações**.
4. Na primeira abertura ele já busca as vagas (leva até 1 minuto).

Requisitos: Android 8.0 ou superior.

> **Dica:** em alguns celulares (Xiaomi, Samsung, Motorola) a economia de bateria
> pode atrasar a busca automática. Se as notificações demorarem, vá em
> *Configurações → Apps → Sentinela → Bateria → Sem restrições*.

### Usando o app
- **Puxe a lista para baixo** (ou toque em ⟳) para buscar agora.
- Toque numa vaga para abrir a página dela e se candidatar.
- O selo **NOVA** e o número nas abas mostram o que você ainda não viu.
- Menu ⋮ → **Frequência da busca** (1h, 3h, 6h, 12h ou 24h; padrão 3h).
- Menu ⋮ → **Status das fontes** mostra se algum site falhou na última busca.

> Já tem uma versão anterior instalada? É só instalar a nova por cima: as vagas e os
> favoritos são mantidos.

---

## 💬 Grupos do WhatsApp

O WhatsApp não tem forma oficial de ler grupos, e ferramentas "piratas" podem fazer
o número ser **banido**. Por isso o app usa um recurso oficial do Android: ele lê as
**notificações** que o WhatsApp mostra no seu celular. Nada sai do celular.

### Configurar (uma vez)
1. Menu ⋮ → **Grupos do WhatsApp** → digite o nome do grupo como aparece no WhatsApp
   (vários grupos: separe por vírgula) → **Salvar**.
2. Permita o **acesso às fotos** quando o app pedir (para ler os prints).
3. O app abre a tela **Acesso a notificações**: ligue o **Sentinela**.
   - Se o Android disser **"Configuração restrita"** (comum no Android 13+ em apps
     instalados por APK): vá em *Configurações → Apps → Sentinela → ⋮ →
     Permitir configurações restritas* e tente de novo. No app, o botão
     **"Liberar configuração restrita"** leva direto para essa tela.
4. No WhatsApp, no grupo:
   - **não silencie** o grupo (grupo silenciado não gera notificação). Pode desligar
     o som e manter as notificações;
   - deixe o **download automático de fotos** ligado e a **Visibilidade de mídia**
     ligada (as fotos precisam ir para a galeria).

Menu ⋮ → **Status das fontes** mostra se as duas permissões estão liberadas.

### Como funciona
- **Mensagem de texto**: se tiver cara de vaga ("vaga", "contrata-se", "currículo",
  "salário", telefone/e-mail…), vira um cartão na aba WhatsApp e você recebe um aviso.
  Conversas como "bom dia" ou "alguém sabe de vaga?" são ignoradas.
- **Print / foto**: o app espera a foto baixar, lê o texto dela (OCR do Google ML Kit,
  feito no próprio celular) e salva se for vaga, junto com a imagem.
- A mesma vaga repostada por outra pessoa não aparece duas vezes.
- Toque no cartão para ver o texto completo e o print. O botão **Abrir WhatsApp** leva ao app.
- Vagas do WhatsApp ficam 30 dias (as favoritas ficam para sempre).

### Modo manual: Compartilhar
Em qualquer print (galeria ou WhatsApp) ou texto, toque em **Compartilhar → Salvar vaga
(Sentinela)**. Funciona para prints antigos, outros grupos ou se o automático falhar.

### Limitações
- Só mensagens que chegarem **depois** de configurar.
- Fotos borradas, tortas ou com letras muito "artísticas" podem ser lidas com erros.
  O print original fica sempre salvo junto.
- Se dois grupos mandarem foto no mesmo minuto, o app pode associar o print ao grupo
  errado (o Android não informa de qual conversa veio cada foto).
- A leitura de texto usa o Google Play Services. Na primeira vez ele baixa o leitor
  (alguns MB); celulares sem Play Store não leem prints.

---

## 🧱 Como o sistema está organizado

```
VagasMonitor/
├── core/   → Java puro: QUEM busca e COMO filtra (roda no PC e no celular)
│   └── br/com/vagasmonitor/core/
│       ├── modelo/   Vaga, Categoria, Modalidade
│       ├── fonte/    Um arquivo por site (GupyPortalFonte, LinkedInFonte…)
│       ├── filtro/   Regras: júnior/estágio, home office, Corumbá… e DetectorDeVaga (textos livres)
│       ├── monitor/  MonitorDeVagas: roda todas as fontes, filtra e tira duplicadas
│       ├── config/   ConfiguracaoPadrao (O QUE monitorar) e SitesExternos (aba "Mais sites")
│       ├── http/     ClienteHttp: requisições com intervalo entre elas
│       ├── util/     Textos e Json (funções auxiliares)
│       └── cli/      MonitorCli: versão de terminal para testar no PC
│
└── app/    → Android: telas, banco local e notificações
    └── br/com/vagasmonitor/app/
        ├── dados/     Banco Room (VagaEntity, VagaDao), VagaRepositorio, Preferencias
        ├── trabalho/  MonitorWorker (busca em 2º plano), Agendador, Notificador
        ├── whatsapp/  Leitor de notificações, OCR dos prints, "Compartilhar → Salvar vaga"
        └── ui/        MainActivity, abas, lista de vagas, detalhes, "Mais sites"
```

Fluxo:

```
WorkManager (a cada N horas) ──► MonitorWorker
        │
        ▼
MonitorDeVagas ──► [Fonte 1, Fonte 2, …]  (busca em paralelo, 4 por vez)
        │               └─ cada fonte tem seu FiltroVaga
        ▼
remove duplicadas ──► VagaRepositorio.salvarResultado() ──► vagas novas? ──► Notificador
                                   │
                                   ▼
                       Banco local (Room) ──► Telas (LiveData atualiza sozinho)
```

### Fontes usadas

| Fonte | Como lê | Painel |
|---|---|---|
| Gupy · LHG Mining (`lhgmining.gupy.io`) | dados da página de carreiras | Corumbá |
| Sólides · Vetorial (`vetorial.vagas.solides.com.br`) | API pública da Sólides | Corumbá |
| Portal Gupy (busca "Corumbá", "Ladário") | dados da página de busca | Corumbá |
| LinkedIn (local: Corumbá-MS) | listagem pública de vagas (sem login) | Corumbá |
| Portal Gupy (14 buscas, várias páginas, filtro remoto) | dados da página de busca | Dev |
| LinkedIn (Brasil, remoto, estágio/júnior; 8 buscas, foco em Java) | listagem pública de vagas (sem login) | Dev |
| LinkedIn: empresas vigiadas (Luizalabs, Magalu, Gazin) | listagem pública de vagas (sem login) | Dev |
| GitHub: soujava/vagas-java, backend-br, frontendbr | API pública do GitHub | Dev |
| Remotive | API pública | Dev |

**Glassdoor e Indeed** bloqueiam leitura automática (respondem "acesso negado").
O app não tenta burlar esse bloqueio: eles ficam na aba **Mais sites**, que abre a
busca pronta no navegador.

---

## ✏️ Como personalizar

Tudo que o app monitora fica em **um arquivo só**:
`core/src/main/java/br/com/vagasmonitor/core/config/ConfiguracaoPadrao.java`

- **Acompanhar outra empresa da Gupy**: descubra o endereço de carreiras dela
  (ex.: `https://empresa.gupy.io`) e adicione `new Empresa("empresa", "Nome")` em `EMPRESAS_GUPY`.
- **Empresa na Sólides** (`https://empresa.vagas.solides.com.br`): adicione em `EMPRESAS_SOLIDES`.
- **Mais termos de busca**: edite `TERMOS_GUPY_DEV`, `TERMOS_LINKEDIN_DEV`, `TERMOS_GUPY_CORUMBA`.
- **Regras de júnior/estágio**: `filtro/Filtros.java`.
- **Novo site**: crie uma classe que implemente `FonteDeVagas` e registre em `ConfiguracaoPadrao`.

Depois de editar, gere o instalador de novo (abaixo).

---

## 🌐 Versão site (módulo `web`)

Mesmas buscas e filtros do app (reaproveita o módulo `core`), feita com **Spring Boot**.

```
web/src/main/java/br/com/vagasmonitor/web/
├── config/    Login (Spring Security + BCrypt), bloqueio após 5 erros, configurações
├── dados/     Banco H2 em arquivo (VagaRegistro, VagaServico)
├── monitor/   Busca automática a cada N horas e aviso no Telegram
├── whatsapp/  Envio de print (OCR com Tesseract) ou texto colado
└── tela/      Páginas (Thymeleaf): abas, favoritas, mais sites, status
web/deploy/    Script de instalação no servidor, publicar.ps1 e GUIA-ORACLE.md
```

### Rodar o site no seu PC (sem servidor)

Na Área de Trabalho ficam dois atalhos (para recriar:
`powershell -ExecutionPolicy Bypass -File windows\criar-atalhos.ps1`):

- **Sentinela**: liga o site escondido em segundo plano e abre `http://localhost:8080`
  no navegador. No primeiro clique pede usuário e senha (a senha fica criptografada
  pelo Windows). Se o site já estiver ligado, só abre o navegador.
- **Parar Sentinela**: desliga o site.

Os dados ficam em `%LOCALAPPDATA%\VagasMonitor` (fora do OneDrive). Para trocar usuário
ou senha: `powershell -ExecutionPolicy Bypass -File windows\iniciar-vagas-monitor.ps1 -TrocarLogin`.
O site só funciona enquanto o PC estiver ligado e só abre no próprio PC.

- No site, as vagas do WhatsApp entram **enviando o print** ou **colando o texto**.
  A leitura automática dos grupos só existe no app Android.
- Testar no PC (abre em http://localhost:8080):
  ```powershell
  $env:VAGAS_USUARIO="teste"; $env:VAGAS_SENHA="uma-senha-local-123"
  .\mvnw.cmd -pl web -am spring-boot:run
  ```

---

## 🛠️ Compilar

O projeto usa duas ferramentas de build:

- **Maven** para o núcleo (`core`) e o site (`web`), em Java 21: arquivo `pom.xml` na raiz.
  Não precisa instalar o Maven: o `mvnw.cmd` (Maven Wrapper) baixa a versão certa sozinho.
- **Gradle** só para o app Android (`app`), porque o Android só compila com ele.
  O app usa o código do núcleo direto da pasta `core/src/main/java`.

Precisa de um **Java 21** (o Android Studio já traz um). Pelo terminal (PowerShell),
dentro da pasta do projeto:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"

.\mvnw.cmd test                    # roda os testes do núcleo e do site
.\mvnw.cmd package                 # gera web\target\vagas-monitor-web.jar
.\mvnw.cmd -q -pl core exec:java   # busca as vagas e mostra no terminal (sem celular)
.\gradlew.bat gerarInstalador      # gera instalador\Sentinela-1.1.2.apk (app Android)
```

No Android Studio: *File → Open* → pasta `VagasMonitor` → botão ▶ Run (app Android).

### Testar no emulador (sem celular)
Já existe um emulador criado, chamado **VagasTeste** (Pixel 6, Android 15). No Android Studio ele
aparece em *Device Manager*. Pelo terminal:

```powershell
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
& "$sdk\emulator\emulator.exe" -avd VagasTeste                       # liga o emulador
& "$sdk\platform-tools\adb.exe" install -r instalador\Sentinela-1.1.2.apk   # instala/atualiza o app
```

### Chave de assinatura
O APK é assinado com a chave em `keystore/vagasmonitor.jks` (senha em
`keystore.properties`). **Guarde esses dois arquivos**: para instalar uma versão
nova por cima da antiga sem perder os favoritos, o APK precisa ser assinado com a
mesma chave. Eles estão no `.gitignore`, então **não suba para o GitHub**.
Se a chave não existir, o build usa a chave de debug automaticamente.

---

## ⚠️ Limitações conhecidas

- Os sites podem mudar o formato das páginas. Se uma fonte parar de funcionar, ela
  aparece em *Status das fontes*. As outras continuam funcionando, e o conserto fica
  só no arquivo daquela fonte em `core/fonte/`.
- Se a internet oscilar, cada requisição é tentada 2 vezes antes de a fonte ser marcada
  com erro. Com internet lenta, a busca completa pode levar alguns minutos.
- O LinkedIn limita buscas repetidas (erro HTTP 429). Por isso o app espera 5 s entre
  as buscas e usa poucos termos. Se aparecer 429, ele tenta de novo na próxima rodada.
- A Vetorial publica vagas de várias cidades do MS (Ribas do Rio Pardo, Paranaíba…).
  Todas aparecem, com a cidade indicada no cartão.
- O Android decide o momento exato da busca automática para poupar bateria. O
  intervalo escolhido é o mínimo, não um horário exato.
