package br.com.vagasmonitor.app.ui;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

import br.com.vagasmonitor.app.R;
import br.com.vagasmonitor.app.dados.Preferencias;
import br.com.vagasmonitor.app.databinding.ActivityMainBinding;
import br.com.vagasmonitor.app.databinding.DialogGruposWhatsappBinding;
import br.com.vagasmonitor.app.trabalho.AgendadorMonitoramento;
import br.com.vagasmonitor.app.whatsapp.PermissoesWhatsApp;

/** Tela principal: barra superior, abas e menu. */
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding b;
    private VagasViewModel viewModel;
    private Preferencias prefs;

    private static final String EXTRA_ABA = "aba";

    private final ActivityResultLauncher<String> pedirPermissaoNotificacao =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), concedida -> { });

    private final ActivityResultLauncher<String> pedirPermissaoFotos =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), concedida -> { });

    /** Abre o app já numa aba (usado pelas notificações e pelo "Compartilhar"). */
    public static Intent abrirNaAba(Context context, Aba aba) {
        return new Intent(context, MainActivity.class)
                .putExtra(EXTRA_ABA, aba.name())
                // CLEAR_TOP + SINGLE_TOP: se o app já estiver aberto, reaproveita a tela e troca de aba.
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        b = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        ajustarMargensDoSistema();
        setSupportActionBar(b.barra);

        viewModel = new ViewModelProvider(this).get(VagasViewModel.class);
        prefs = new Preferencias(this);

        configurarAbas();
        viewModel.buscaEmAndamento().observe(this, infos -> atualizarSubtitulo());

        pedirPermissaoDeNotificacao();
        if (savedInstanceState == null && prefs.getUltimaBusca() == 0) {
            viewModel.buscarAgora(); // primeira vez que o app abre
        }
        if (savedInstanceState == null) {
            irParaAbaPedida(getIntent());
        }
    }

    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        irParaAbaPedida(intent);
    }

    private void irParaAbaPedida(Intent intent) {
        String aba = intent == null ? null : intent.getStringExtra(EXTRA_ABA);
        if (aba != null) {
            b.paginas.setCurrentItem(Aba.valueOf(aba).ordinal(), false);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        atualizarSubtitulo();
    }

    private void configurarAbas() {
        b.paginas.setAdapter(new PaginasAdapter(this));
        new TabLayoutMediator(b.abas, b.paginas,
                (aba, posicao) -> aba.setText(Aba.values()[posicao].getTitulo())).attach();

        // Bolinha com o número de vagas novas em cada aba.
        for (Aba aba : Aba.values()) {
            if (aba.getCategoria() == null) {
                continue;
            }
            TabLayout.Tab tab = b.abas.getTabAt(aba.ordinal());
            viewModel.contarNovas(aba.getCategoria()).observe(this, novas -> {
                if (tab == null) {
                    return;
                }
                if (novas != null && novas > 0) {
                    BadgeDrawable selo = tab.getOrCreateBadge();
                    selo.setNumber(novas);
                    // Afasta a bolinha para a direita para não cobrir o nome da aba.
                    selo.setHorizontalOffsetWithText(-dp(5));
                    selo.setVisible(true);
                } else {
                    tab.removeBadge();
                }
            });
        }
    }

    private void atualizarSubtitulo() {
        long ultima = prefs.getUltimaBusca();
        b.barra.setSubtitle(ultima == 0
                ? getString(R.string.nunca_atualizado)
                : getString(R.string.atualizado_em, Formatos.dataHora(ultima)));
    }

    // ----- menu -----

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_principal, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.acao_atualizar) {
            viewModel.buscarAgora();
        } else if (id == R.id.acao_marcar_vistas) {
            viewModel.marcarTodasVistas();
        } else if (id == R.id.acao_frequencia) {
            escolherFrequencia();
        } else if (id == R.id.acao_notificacoes) {
            alternarNotificacoes();
        } else if (id == R.id.acao_whatsapp) {
            configurarGruposWhatsApp();
        } else if (id == R.id.acao_status) {
            mostrarStatus();
        } else {
            return super.onOptionsItemSelected(item);
        }
        return true;
    }

    private void escolherFrequencia() {
        int[] horas = Preferencias.INTERVALOS_HORAS;
        String[] opcoes = new String[horas.length];
        int atual = 0;
        for (int i = 0; i < horas.length; i++) {
            opcoes[i] = getResources().getQuantityString(R.plurals.a_cada_horas, horas[i], horas[i]);
            if (horas[i] == prefs.getIntervaloHoras()) {
                atual = i;
            }
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.frequencia_titulo)
                .setSingleChoiceItems(opcoes, atual, (dialogo, escolha) -> {
                    prefs.setIntervaloHoras(horas[escolha]);
                    AgendadorMonitoramento.agendarPeriodico(this, horas[escolha]);
                    dialogo.dismiss();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void alternarNotificacoes() {
        boolean ativar = !prefs.isNotificacoesAtivas();
        prefs.setNotificacoesAtivas(ativar);
        new MaterialAlertDialogBuilder(this)
                .setMessage(ativar ? R.string.notificacoes_ligadas : R.string.notificacoes_desligadas)
                .setPositiveButton(android.R.string.ok, null)
                .show();
        if (ativar) {
            pedirPermissaoDeNotificacao();
        }
    }

    // ----- WhatsApp -----

    private void configurarGruposWhatsApp() {
        DialogGruposWhatsappBinding campos = DialogGruposWhatsappBinding.inflate(getLayoutInflater());
        campos.grupos.setText(prefs.getGruposWhatsAppTexto());
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.menu_whatsapp)
                .setView(campos.getRoot())
                .setPositiveButton(R.string.salvar, (d, w) -> {
                    CharSequence texto = campos.grupos.getText();
                    prefs.setGruposWhatsApp(texto == null ? "" : texto.toString());
                    if (!prefs.getGruposWhatsApp().isEmpty()) {
                        pedirPermissoesWhatsApp();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /** Fotos: pede direto. Notificações: o Android só deixa ligar nas Configurações. */
    private void pedirPermissoesWhatsApp() {
        if (!PermissoesWhatsApp.temAcessoFotos(this)) {
            pedirPermissaoFotos.launch(PermissoesWhatsApp.permissaoFotos());
        }
        if (PermissoesWhatsApp.temAcessoNotificacoes(this)) {
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.acesso_notificacoes_titulo)
                .setMessage(R.string.acesso_notificacoes_explicacao)
                .setPositiveButton(R.string.abrir_configuracoes,
                        (d, w) -> abrirConfiguracao(PermissoesWhatsApp.telaAcessoNotificacoes(this)))
                .setNeutralButton(R.string.config_restrita,
                        (d, w) -> abrirConfiguracao(PermissoesWhatsApp.telaInfoDoApp(this)))
                .setNegativeButton(R.string.depois, null)
                .show();
    }

    private void abrirConfiguracao(Intent tela) {
        try {
            startActivity(tela);
        } catch (ActivityNotFoundException e) {
            startActivity(PermissoesWhatsApp.telaInfoDoApp(this));
        }
    }

    private String statusWhatsApp() {
        String grupos = prefs.getGruposWhatsAppTexto();
        return getString(R.string.status_whatsapp,
                grupos.isEmpty() ? getString(R.string.nenhum) : grupos,
                getString(PermissoesWhatsApp.temAcessoNotificacoes(this) ? R.string.liberado : R.string.bloqueado),
                getString(PermissoesWhatsApp.temAcessoFotos(this) ? R.string.liberado : R.string.bloqueado));
    }

    private void mostrarStatus() {
        String erros = prefs.getUltimosErros();
        String mensagem = getString(R.string.status_mensagem,
                getResources().getQuantityString(R.plurals.a_cada_horas,
                        prefs.getIntervaloHoras(), prefs.getIntervaloHoras()),
                getString(prefs.isNotificacoesAtivas() ? R.string.sim : R.string.nao),
                erros.isEmpty() ? getString(R.string.status_sem_erros) : erros)
                + "\n\n" + statusWhatsApp();
        AlertDialog dialogo = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.status_titulo)
                .setMessage(mensagem)
                .setPositiveButton(android.R.string.ok, null)
                .create();
        dialogo.show();
    }

    // ----- utilidades -----

    private void pedirPermissaoDeNotificacao() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            pedirPermissaoNotificacao.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    private int dp(int valor) {
        return Math.round(valor * getResources().getDisplayMetrics().density);
    }

    /** Evita que a barra de status e a de navegação do Android cubram o app. */
    private void ajustarMargensDoSistema() {
        ViewCompat.setOnApplyWindowInsetsListener(b.getRoot(), (v, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(barras.left, barras.top, barras.right, barras.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }
}
