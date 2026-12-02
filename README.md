# Sentinela 🔭

**Monitor de vagas de emprego em Java.** Ele busca vagas sozinho em vários sites,
separa as que interessam e mostra tudo num painel web, com app Android.

Criei o Sentinela para a minha própria busca de emprego. Ele acompanha **vagas em Corumbá-MS**,
incluindo mineradoras da região, e **vagas de desenvolvedor júnior e estágio em home office**,
com foco em Java. Ele está em uso: roda no meu PC a cada 2 horas.

![Painel Dev Remoto](docs/prints/painel-dev.png)

<details>
<summary>Mais telas (modo escuro e painel de Corumbá)</summary>

![Modo escuro](docs/prints/painel-dev-escuro.png)
![Painel Corumbá-MS](docs/prints/painel-corumba.png)

</details>

---

## O que ele faz

- **Busca em várias fontes**: Gupy (portal e páginas de empresas), LinkedIn, Sólides,
  GitHub (SouJava, backend-br, frontendbr) e Remotive. Cerca de 80 consultas por rodada.
- **Filtra com regras próprias**:
  - **nível**: estágio, júnior, "Júnior/Pleno", *Early Career*, *Associate*;
  - **área**: separa "Desenvolvimento de Software" de "Desenvolvimento Imobiliário";
  - **modalidade**: home office;
  - **descarte de ruído**: anúncios em massa de agências e vagas paradas há meses.
- **Destaca Java**: as vagas de Java aparecem primeiro, com etiqueta própria.
- **Remove repetidas**: a mesma vaga vinda de dois sites aparece uma vez só.
- **Painel web**:
  - busca instantânea e filtros combináveis (Java + Júnior);
  - favoritas e aba **Candidaturas**, onde ficam as vagas em que já me candidatei;
  - modo escuro automático.
- **App Android**: busca em segundo plano, notificação de vaga nova e leitura de
  **prints de vagas de grupos de WhatsApp** com OCR.

## Tecnologias

| Parte | Tecnologias |
|---|---|
| Linguagem | **Java 21** |
| Back-end / site | **Spring Boot 4**, Spring MVC, **Spring Security**, **Spring Data JPA** (Hibernate), Thymeleaf, H2 |
| Busca nas fontes | OkHttp (HTTP), Gson (JSON), jsoup (HTML), consumo de **APIs REST** (GitHub, Sólides, Remotive) |
| App mobile | Android nativo em Java: Room, WorkManager, ML Kit (OCR) |
| Build | **Maven** multimódulo (núcleo + site) com Maven Wrapper; Gradle só no app Android |
| Testes | **JUnit** (JUnit 4 no núcleo, JUnit Jupiter no site) + MockMvc: **40 testes automatizados** |
| Front-end | HTML, CSS e JavaScript puro (sem framework), responsivo |

## Arquitetura

```
core/  → Java puro: quem busca e como filtra. É o mesmo código no site e no app.
│        fonte/    um arquivo por site (GupyPortalFonte, LinkedInFonte, GitHubVagasFonte…)
│        filtro/   regras de nível, área, modalidade e data (Filtros)
│        monitor/  MonitorDeVagas: roda as fontes em paralelo, filtra e tira duplicadas
│        http/     ClienteHttp: intervalo entre requisições, pausa automática após HTTP 429
web/   → Spring Boot: banco (JPA), busca agendada (@Scheduled), páginas e segurança
app/   → Android: banco local (Room), busca em 2º plano (WorkManager), notificações
```

```
Agendador (a cada 2 h) ──► MonitorDeVagas ──► [Gupy, LinkedIn, GitHub, Sólides, Remotive…]
                                 │                (4 em paralelo, cada fonte com seu filtro)
                                 ▼
                      remove duplicadas ──► banco ──► painel web / notificação no app
```

## Pontos que eu destaco

- **Segurança**:
  - política de conteúdo (CSP) sem scripts de terceiros, proteção CSRF e senha com BCrypt;
  - bloqueio após várias tentativas de login erradas;
  - proteção contra *DNS rebinding* no modo local;
  - links externos validados (só `http/https`).
- **Respeito aos sites**: intervalo entre requisições, pausa automática quando o site pede
  (HTTP 429) e nenhuma tentativa de burlar bloqueios. Glassdoor e Indeed bloqueiam leitura
  automática, então viram atalhos na aba "Mais sites".
- **Baseado em dados**: o filtro de vagas júnior foi ajustado com uma ferramenta de diagnóstico
  (`DiagnosticoJunior`), que lista as vagas recusadas e o motivo. Os títulos reais que estavam
  ficando de fora viraram testes automatizados.
- **Dependências seguras**: as bibliotecas passaram por verificação de vulnerabilidades e
  atualização (ex.: jsoup).

## Como rodar

Precisa de **Java 21**. O Maven não precisa ser instalado: o `mvnw` baixa sozinho.

```bash
./mvnw test        # roda os 40 testes
./mvnw package     # gera web/target/vagas-monitor-web.jar

# o site exige login: escolha um usuário e uma senha (mínimo 10 caracteres)
export VAGAS_USUARIO=admin VAGAS_SENHA=uma-senha-forte
java -jar web/target/vagas-monitor-web.jar   # abre em http://localhost:8080
```
Guia completo, com app Android, WhatsApp, servidor na nuvem e personalização: **[docs/GUIA.md](docs/GUIA.md)**.

---

Feito por **Douglas**, desenvolvedor Java júnior ·
[LinkedIn](https://www.linkedin.com/in/douglas-arguello/)
