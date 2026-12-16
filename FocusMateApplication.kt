package com.focusmate.app

import android.app.Application
import com.focusmate.app.data.local.FocusMateDatabase
import com.focusmate.app.data.repository.FocusMateRepository

class FocusMateApplication : Application() {
    val database: FocusMateDatabase by lazy { FocusMateDatabase.getInstance(this) }
    val repository: FocusMateRepository by lazy { FocusMateRepository(this, database) }
}
