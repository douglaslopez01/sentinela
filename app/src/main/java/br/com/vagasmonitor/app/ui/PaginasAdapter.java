package br.com.vagasmonitor.app.ui;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

/** Cria o conteúdo de cada aba. */
class PaginasAdapter extends FragmentStateAdapter {

    PaginasAdapter(@NonNull FragmentActivity activity) {
        super(activity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int posicao) {
        Aba aba = Aba.values()[posicao];
        return aba == Aba.MAIS_SITES ? new SitesFragment() : ListaVagasFragment.para(aba);
    }

    @Override
    public int getItemCount() {
        return Aba.values().length;
    }
}
