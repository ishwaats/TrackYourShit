package com.trackyourshit.app

import android.app.Application
import com.trackyourshit.app.data.BuiltInFoods
import com.trackyourshit.app.data.DefaultExercises
import com.trackyourshit.app.data.DishBook
import com.trackyourshit.app.data.Graph
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Graph.init(this)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            if (Graph.db.foods().builtinCount() == 0) Graph.db.foods().insertAll(BuiltInFoods.all)
            if (Graph.db.foods().dishCount() == 0) Graph.db.foods().insertAll(DishBook.all)
            if (Graph.db.gym().exerciseCount() == 0) Graph.db.gym().insertExercises(DefaultExercises.all)
        }
    }
}
