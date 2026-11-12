#!/usr/bin/env bash
# =====================================================================
# Instala (ou atualiza) o Vagas Monitor num servidor Ubuntu 22.04/24.04
# (ex.: máquina "Always Free" da Oracle Cloud).
#
# Uso (no servidor):   sudo bash instalar-servidor.sh <IP-PÚBLICO> [domínio]
#   - o arquivo vagas-monitor-web.jar precisa estar na mesma pasta
#   - sem domínio próprio, o site fica em https://<ip-com-traços>.sslip.io
#
# Pode rodar de novo a qualquer momento para atualizar: os dados, o
# usuário e a senha são mantidos.
# =====================================================================
set -euo pipefail

IP="${1:-}"
DOMINIO="${2:-}"
PASTA_SCRIPT="$(cd "$(dirname "$0")" && pwd)"
JAR_ORIGEM="$PASTA_SCRIPT/vagas-monitor-web.jar"
PASTA_APP=/opt/vagas-monitor
PASTA_DADOS=/var/lib/vagas-monitor
ARQUIVO_ENV=/etc/vagas-monitor.env

passo() { printf '\n\033[1;34m==> %s\033[0m\n' "$*"; }
falha() { printf '\n\033[1;31mERRO: %s\033[0m\n' "$*" >&2; exit 1; }

[ "$(id -u)" -eq 0 ] || falha "rode com sudo: sudo bash $0 <IP-PÚBLICO>"
[ -f "$JAR_ORIGEM" ] || falha "não achei $JAR_ORIGEM (envie o .jar junto com este script)"
if [ -z "$DOMINIO" ]; then
    [[ "$IP" =~ ^[0-9]+\.[0-9]+\.[0-9]+\.[0-9]+$ ]] || falha "informe o IP público: sudo bash $0 129.146.10.20"
    DOMINIO="${IP//./-}.sslip.io"
fi

passo "1/7 Instalando Java 21, Tesseract (leitura de prints) e Caddy (HTTPS)"
export DEBIAN_FRONTEND=noninteractive
apt-get update -qq
apt-get install -y -qq openjdk-21-jre-headless tesseract-ocr tesseract-ocr-por tesseract-ocr-eng \
    iptables-persistent curl gnupg >/dev/null
if ! apt-get install -y -qq caddy >/dev/null 2>&1; then
    # Ubuntu mais antigo: usa o repositório oficial do Caddy.
    curl -1sLf https://dl.cloudsmith.io/public/caddy/stable/gpg.key \
        | gpg --dearmor --yes -o /usr/share/keyrings/caddy-stable-archive-keyring.gpg
    curl -1sLf https://dl.cloudsmith.io/public/caddy/stable/debian.deb.txt \
        > /etc/apt/sources.list.d/caddy-stable.list
    apt-get update -qq && apt-get install -y -qq caddy >/dev/null
fi

passo "2/7 Criando usuário de sistema e pastas"
id vagas >/dev/null 2>&1 || useradd --system --home-dir "$PASTA_DADOS" --shell /usr/sbin/nologin vagas
install -d -o root -g root -m 755 "$PASTA_APP"
install -d -o vagas -g vagas -m 700 "$PASTA_DADOS"
install -o root -g root -m 644 "$JAR_ORIGEM" "$PASTA_APP/vagas-monitor-web.jar"

passo "3/7 Configurando login (usuário e senha do site)"
if [ ! -f "$ARQUIVO_ENV" ]; then
    while true; do
        read -r -p "Escolha um nome de usuário para entrar no site: " USUARIO
        [[ "$USUARIO" =~ ^[A-Za-z0-9._-]{3,30}$ ]] && break
        echo "Use de 3 a 30 letras, números, ponto, hífen ou sublinhado (sem espaços)."
    done
    while true; do
        read -r -s -p "Escolha uma senha (mínimo 10 caracteres, sem aspas, barra invertida ou espaço): " SENHA; echo
        read -r -s -p "Repita a senha: " SENHA2; echo
        [ "$SENHA" = "$SENHA2" ] || { echo "As senhas não conferem. Tente de novo."; continue; }
        [ "${#SENHA}" -ge 10 ] || { echo "Senha muito curta. Use pelo menos 10 caracteres."; continue; }
        case "$SENHA" in
            *'"'*|*"'"*|*'\'*|*[[:space:]]*) echo "Não use aspas, barra invertida ou espaço."; continue ;;
        esac
        break
    done
    umask 077
    cat > "$ARQUIVO_ENV" <<EOF
# Configurações do Vagas Monitor. Depois de editar: sudo systemctl restart vagas-monitor
VAGAS_USUARIO=$USUARIO
VAGAS_SENHA=$SENHA
VAGAS_INTERVALO_HORAS=3
VAGAS_PASTA_DADOS=$PASTA_DADOS

# Avisos no Telegram (opcional; veja o GUIA-ORACLE.md):
#VAGAS_TELEGRAM_TOKEN=
#VAGAS_TELEGRAM_CHAT_ID=
EOF
    chown root:vagas "$ARQUIVO_ENV"
    chmod 640 "$ARQUIVO_ENV"
    echo "Login salvo em $ARQUIVO_ENV (só o administrador consegue ler)."
else
    echo "Login já configurado anteriormente: mantido."
fi

passo "4/7 Criando o serviço (liga sozinho junto com o servidor)"
MEMORIA_MB=$(awk '/MemTotal/ {print int($2/1024)}' /proc/meminfo)
if [ "$MEMORIA_MB" -lt 2048 ]; then HEAP=384m; else HEAP=768m; fi
cat > /etc/systemd/system/vagas-monitor.service <<EOF
[Unit]
Description=Vagas Monitor (site)
After=network-online.target
Wants=network-online.target

[Service]
User=vagas
Group=vagas
EnvironmentFile=$ARQUIVO_ENV
ExecStart=/usr/bin/java -Xmx$HEAP -XX:+UseSerialGC -jar $PASTA_APP/vagas-monitor-web.jar
Restart=on-failure
RestartSec=10
# Proteções: o programa só consegue escrever na própria pasta de dados.
NoNewPrivileges=true
ProtectSystem=strict
ProtectHome=true
PrivateTmp=true
PrivateDevices=true
ProtectKernelTunables=true
ProtectKernelModules=true
ProtectControlGroups=true
RestrictSUIDSGID=true
LockPersonality=true
ReadWritePaths=$PASTA_DADOS

[Install]
WantedBy=multi-user.target
EOF

passo "5/7 Configurando HTTPS gratuito (Let's Encrypt) para $DOMINIO"
cat > /etc/caddy/Caddyfile <<EOF
$DOMINIO {
    encode gzip
    reverse_proxy 127.0.0.1:8080
    header Strict-Transport-Security "max-age=31536000"
}
EOF

passo "6/7 Liberando as portas 80 e 443 no firewall do servidor"
# As imagens Ubuntu da Oracle bloqueiam tudo menos SSH (22) por padrão.
for porta in 80 443; do
    iptables -C INPUT -p tcp --dport "$porta" -m conntrack --ctstate NEW -j ACCEPT 2>/dev/null \
        || iptables -I INPUT -p tcp --dport "$porta" -m conntrack --ctstate NEW -j ACCEPT
done
netfilter-persistent save >/dev/null

passo "7/7 Ligando tudo"
systemctl daemon-reload
systemctl enable --now vagas-monitor >/dev/null
systemctl restart vagas-monitor
systemctl enable caddy >/dev/null
systemctl restart caddy

echo -n "Aguardando o site iniciar"
for _ in $(seq 1 60); do
    if curl -s -o /dev/null http://127.0.0.1:8080/entrar; then echo " ok"; break; fi
    echo -n "."; sleep 2
done
curl -s -o /dev/null http://127.0.0.1:8080/entrar || falha "o site não iniciou. Veja: sudo journalctl -u vagas-monitor -n 50"

tesseract --list-langs 2>/dev/null | grep -q '^por$' && OCR="ok" || OCR="FALHOU"

cat <<EOF

=====================================================================
 Pronto!  Abra no navegador (celular ou PC):

     https://$DOMINIO

 - O certificado HTTPS pode levar até 1 minuto na primeira vez.
 - Leitura de prints (OCR em português): $OCR
 - A primeira busca de vagas começa 30 segundos após ligar.

 Comandos úteis:
   sudo systemctl status vagas-monitor        (está rodando?)
   sudo journalctl -u vagas-monitor -f        (ver o que está acontecendo)
   sudo nano $ARQUIVO_ENV       (mudar senha, Telegram, frequência)
   sudo systemctl restart vagas-monitor       (aplicar mudanças)
=====================================================================
EOF
