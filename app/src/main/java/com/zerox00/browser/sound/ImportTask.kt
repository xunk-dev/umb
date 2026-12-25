package com.zerox00.browser.sound

import kotlinx.coroutines.Job
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ImportTask {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    var busy by mutableStateOf(false)
        private set
    var name by mutableStateOf<String?>(null)
        private set
    var problem by mutableStateOf<Int?>(null)
        private set
    var done by mutableIntStateOf(0)
        private set

    private var job: Job? = null
    private var round = 0

    fun run(picked: String?, work: suspend () -> Int?) {
        if (busy) return
        busy = true
        name = picked
        problem = null
        val mine = ++round
        job = scope.launch {
            try {
                problem = work()
            } finally {
                if (mine == round) finish()
            }
        }
    }

    fun cancel() {
        if (!busy) return
        round++
        job?.cancel()
        finish()
    }

    private fun finish() {
        busy = false
        name = null
        done++
    }

    fun report(message: Int) {
        problem = message
    }

    fun dismiss() {
        problem = null
    }
}

val soundImports = ImportTask()
val cameraImports = ImportTask()
