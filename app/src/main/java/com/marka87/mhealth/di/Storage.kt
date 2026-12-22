package com.marka87.mhealth.di

import android.content.Context
import androidx.room.Room
import com.marka87.mhealth.data.HealthDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object Storage {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): HealthDatabase =
        Room.databaseBuilder(context, HealthDatabase::class.java, "health.db").build()
}
