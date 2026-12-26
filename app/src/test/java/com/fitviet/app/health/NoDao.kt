package com.fitviet.app.health

import com.fitviet.app.data.local.dao.MeasurementDao
import com.fitviet.app.data.local.dao.WorkoutSessionDao
import java.lang.reflect.Proxy

/** DAO stand-ins for tests that must not touch them: any call fails the test. */
object NoDao {
    private inline fun <reified T> unused(): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
            throw AssertionError("unexpected DAO call: ${method.name}")
        } as T

    val sessions: WorkoutSessionDao = unused()
    val measurements: MeasurementDao = unused()
}
