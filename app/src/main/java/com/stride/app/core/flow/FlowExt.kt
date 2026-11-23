package com.stride.app.core.flow

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.transform

// The first value goes through at once, later values wait their turn and only the newest
// one is kept, so the last change is never lost and a busy source cannot flood the screen
fun <T> Flow<T>.throttleLatest(periodMillis: Long): Flow<T> =
    conflate().transform { value ->
        emit(value)
        delay(periodMillis)
    }
