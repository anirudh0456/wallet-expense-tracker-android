package com.wallet.expensetracker

import android.app.Application
import androidx.room.Room
import com.wallet.expensetracker.data.Prefs
import com.wallet.expensetracker.data.WalletDatabase
import com.wallet.expensetracker.data.WalletRepository

class WalletApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

class AppContainer(app: Application) {
    private val database: WalletDatabase = Room.databaseBuilder(
        app,
        WalletDatabase::class.java,
        "wallet.db"
    ).build()

    val repository = WalletRepository(database.dao())
    val prefs = Prefs(app)
}
