package tech.kissolutions.ricardo.focusmode.di

import android.content.Context
import androidx.room.Room

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import tech.kissolutions.ricardo.focusmode.BuildConfig
import tech.kissolutions.ricardo.focusmode.data.FocusSessionRepositoryImpl
import tech.kissolutions.ricardo.focusmode.data.local.FocusDatabase
import tech.kissolutions.ricardo.focusmode.data.remote.FocusApi
import tech.kissolutions.ricardo.focusmode.device.AccelerometerMovementMonitor
import tech.kissolutions.ricardo.focusmode.device.AndroidNotificationDispatcher
import tech.kissolutions.ricardo.focusmode.device.MicrophoneNoiseMonitor
import tech.kissolutions.ricardo.focusmode.domain.FocusSessionRepository
import tech.kissolutions.ricardo.focusmode.domain.NotificationDispatcher
import tech.kissolutions.ricardo.focusmode.domain.SensorMonitor

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val database = Room.databaseBuilder(
        appContext,
        FocusDatabase::class.java,
        "focus-mode.db",
    ).build()

    private val api = Retrofit.Builder()
        .baseUrl(BuildConfig.FOCUS_API_BASE_URL)
        .client(OkHttpClient.Builder().build())
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(FocusApi::class.java)

    val repository: FocusSessionRepository = FocusSessionRepositoryImpl(
        dao = database.focusSessionDao(),
        api = api,
    )

    val microphoneMonitor: SensorMonitor = MicrophoneNoiseMonitor(appContext)
    val movementMonitor: SensorMonitor = AccelerometerMovementMonitor(appContext)
    val notificationDispatcher: NotificationDispatcher = AndroidNotificationDispatcher(appContext)
}
