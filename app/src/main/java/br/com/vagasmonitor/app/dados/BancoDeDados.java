package br.com.vagasmonitor.app.dados;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.room.Room;
import androidx.room.RoomDatabase;

/** Banco SQLite local (Room). Uma única instância para o app inteiro. */
@Database(entities = {VagaEntity.class}, version = 2, exportSchema = false)
public abstract class BancoDeDados extends RoomDatabase {

    /** Versão 1.1 do app: colunas para mensagens e prints do WhatsApp (mantém os favoritos). */
    static final Migration DA_1_PARA_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE vagas ADD COLUMN texto TEXT");
            db.execSQL("ALTER TABLE vagas ADD COLUMN imagem TEXT");
        }
    };

    private static volatile BancoDeDados instancia;

    public abstract VagaDao vagaDao();

    public static BancoDeDados get(Context context) {
        if (instancia == null) {
            synchronized (BancoDeDados.class) {
                if (instancia == null) {
                    instancia = Room.databaseBuilder(context.getApplicationContext(),
                                    BancoDeDados.class, "vagas.db")
                            .addMigrations(DA_1_PARA_2)
                            .fallbackToDestructiveMigration(true)
                            .build();
                }
            }
        }
        return instancia;
    }
}
