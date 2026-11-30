package com.aturdana.app

import android.content.Context
import com.aturdana.app.data.local.AppDatabase
import com.aturdana.app.data.repository.AuthRepository
import com.aturdana.app.data.repository.FinanceRepository
import com.aturdana.app.util.SessionManager

/** Penyedia dependensi sederhana (manual DI) untuk seluruh aplikasi. */
class AppContainer(context: Context) {
    val database: AppDatabase = AppDatabase.get(context)
    val session = SessionManager(context)
    val authRepository = AuthRepository(context.applicationContext, database.userDao())
    val financeRepository = FinanceRepository(database)
}

val Context.appContainer: AppContainer
    get() = (applicationContext as AturDanaApp).container
