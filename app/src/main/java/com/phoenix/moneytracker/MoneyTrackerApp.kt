package com.phoenix.moneytracker

import android.app.Application
import com.phoenix.moneytracker.data.local.AppDatabase
import com.phoenix.moneytracker.data.repository.MoneyRepository

class MoneyTrackerApp : Application() {
    val database by lazy { AppDatabase.getInstance(this) }
    val repository by lazy { MoneyRepository(database) }
}
