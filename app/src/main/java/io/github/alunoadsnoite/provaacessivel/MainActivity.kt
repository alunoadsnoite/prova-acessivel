package io.github.alunoadsnoite.provaacessivel

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.room.Room
import io.github.alunoadsnoite.provaacessivel.data.AppDatabase
import io.github.alunoadsnoite.provaacessivel.ui.ProvaAcessivelApp
import io.github.alunoadsnoite.provaacessivel.ui.ProvaAcessivelTheme

class MainActivity : ComponentActivity() {

    private val db: AppDatabase by lazy {
        Room.databaseBuilder(applicationContext, AppDatabase::class.java, "prova-acessivel.db")
            .build()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ProvaAcessivelTheme {
                ProvaAcessivelApp(db)
            }
        }
    }
}
