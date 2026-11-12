# Colocar o Vagas Monitor no ar na Oracle Cloud (grátis)

Ao final você terá um endereço como **`https://129-146-10-20.sslip.io`** que abre no
celular ou em qualquer PC, com login e senha, buscando vagas 24 horas por dia.

Tempo estimado: 30–40 minutos na primeira vez.

---

## 1. Criar a conta (você faz)

1. Acesse **cloud.oracle.com** → **Sign Up** (criar conta gratuita).
2. Escolha a região **Brazil East (São Paulo)**. Ela **não pode ser trocada depois**.
3. A Oracle pede um **cartão de crédito só para verificação**. Os recursos marcados
   como **"Always Free"** não são cobrados.

> ⚠️ Cuidado para não criar nada que não tenha o selo **Always Free**.
> Siga exatamente as opções abaixo.

## 2. Criar a máquina virtual

1. No painel: **☰ → Compute → Instances → Create instance**.
2. **Name:** `vagas-monitor`.
3. **Image and shape → Edit**:
   - **Image:** *Canonical Ubuntu* **24.04**.
   - **Shape:** *Ampere* → **VM.Standard.A1.Flex** com **1 OCPU e 6 GB** de memória
     (selo *Always Free-eligible*).
     - Se aparecer "Out of capacity", use **VM.Standard.E2.1.Micro** (AMD, 1 GB, também
       Always Free) ou tente de novo mais tarde.
4. **Networking:** deixe criar uma rede nova e marque **Assign a public IPv4 address**.
5. **Add SSH keys → Generate a key pair for me → Save private key**.
   Guarde o arquivo `.key` baixado (ex.: em `Downloads`). **Sem ele você não entra na máquina.**
6. **Create**. Espere ficar **Running** e anote o **Public IP address** (ex.: `129.146.10.20`).

## 3. Abrir as portas 80 e 443 (HTTPS)

1. Na página da instância, clique na **Subnet** (em *Primary VNIC*).
2. **Security Lists → Default Security List → Add Ingress Rules**:
   - Source CIDR: `0.0.0.0/0` · IP Protocol: **TCP** · Destination Port Range: **80**
   - Repita com a porta **443**.
3. **Add Ingress Rules**.

(O firewall *dentro* da máquina, o script configura sozinho.)

## 4. Instalar o site (um comando no seu PC)

No **PowerShell**, dentro da pasta `VagasMonitor`:

```powershell
.\web\deploy\publicar.ps1 -Ip 129.146.10.20 -Chave "$HOME\Downloads\ssh-key-2026-11-12.key"
```

(troque o IP e o nome do arquivo `.key` pelos seus)

- Na primeira conexão pode aparecer *"Are you sure you want to continue connecting?"*:
  digite `yes`.
- O script pede para você **escolher o usuário e a senha do site**. Use uma senha forte
  (mínimo 10 caracteres) e **diferente** das suas outras senhas.
- No final ele mostra o endereço do seu site. 🎉

Se o PowerShell disser que scripts estão desativados, rode antes (só nesta janela):

```powershell
Set-ExecutionPolicy -Scope Process Bypass
```

## 5. Acessar

Abra o endereço mostrado (ex.: `https://129-146-10-20.sslip.io`), entre com seu usuário
e senha e marque **"Manter conectado"** no celular.

**Dica:** no celular, menu do navegador → **Adicionar à tela inicial**. O site vira um
ícone, como um app, sem precisar instalar nada.

---

## Avisos no Telegram (opcional, recomendado)

Um site não consegue mandar notificação para o celular sozinho. Com o Telegram (grátis)
você recebe uma mensagem quando surgirem vagas novas.

1. No Telegram, abra o **@BotFather** → `/newbot` → escolha um nome. Ele responde com um
   **token** (ex.: `7123456789:AAH...`).
2. Abra o seu bot novo e mande qualquer mensagem (ex.: "oi").
3. No navegador, abra `https://api.telegram.org/bot<SEU_TOKEN>/getUpdates` e procure
   `"chat":{"id":123456789` → esse número é o seu **chat id**.
4. No servidor:
   ```bash
   ssh -i "SUA_CHAVE.key" ubuntu@SEU_IP
   sudo nano /etc/vagas-monitor.env
   ```
   Tire o `#` das duas linhas do Telegram e preencha:
   ```
   VAGAS_TELEGRAM_TOKEN=7123456789:AAH...
   VAGAS_TELEGRAM_CHAT_ID=123456789
   ```
   Salve (Ctrl+O, Enter, Ctrl+X) e rode `sudo systemctl restart vagas-monitor`.
5. Na página **Status** do site deve aparecer "Avisos no Telegram: ligados".

---

## Atualizar o site depois de mudanças

Rode o mesmo comando do passo 4. Seus dados, usuário e senha são mantidos.

## Trocar a senha ou a frequência

```bash
sudo nano /etc/vagas-monitor.env      # VAGAS_SENHA=... ou VAGAS_INTERVALO_HORAS=...
sudo systemctl restart vagas-monitor
```

## Backup

Tudo (vagas, favoritos e prints) fica em `/var/lib/vagas-monitor`. Para copiar para o PC:

```powershell
ssh -i "SUA_CHAVE.key" ubuntu@SEU_IP "sudo tar czf - -C /var/lib vagas-monitor" > backup-vagas.tar.gz
```

---

## Problemas comuns

| Sintoma | Solução |
|---|---|
| O navegador não abre o site | Confira as regras de entrada 80/443 (passo 3) e se a instância está *Running* |
| "Sua conexão não é particular" | Espere 1–2 min (o certificado está sendo emitido). Se continuar, rode `sudo journalctl -u caddy -n 30` |
| Certificado não emite (limite do sslip.io) | Crie um domínio grátis em **duckdns.org** apontando para o IP e rode o passo 4 com `-Dominio seunome.duckdns.org` |
| Senha não aceita | Depois de 5 erros o IP fica bloqueado por 15 minutos |
| Ver o que o programa está fazendo | `sudo journalctl -u vagas-monitor -f` |

## Segurança: o que já vem configurado

- **HTTPS** com certificado Let's Encrypt, renovado automaticamente pelo Caddy.
- O programa Java só aceita conexões **da própria máquina**. Só o Caddy (HTTPS) fica exposto.
- **Senha guardada com BCrypt**, bloqueio após 5 tentativas erradas, proteção CSRF e
  cabeçalhos contra *clickjacking* e scripts de terceiros.
- O serviço roda com um **usuário sem privilégios** e só pode escrever na pasta de dados.
- O site pede para **não aparecer no Google** (`noindex`).

**Importante:** mantenha o servidor atualizado de vez em quando:

```bash
sudo apt update && sudo apt upgrade -y
```

> A Oracle pode desligar máquinas *Always Free* que ficam **ociosas** por 7 dias seguidos
> (CPU muito baixa). Se isso acontecer, ligue de novo pelo painel (*Start*). Os dados ficam
> guardados. Para evitar de vez, é possível converter a conta para *Pay As You Go*: continua
> sem cobrança enquanto você usar só recursos *Always Free*.
