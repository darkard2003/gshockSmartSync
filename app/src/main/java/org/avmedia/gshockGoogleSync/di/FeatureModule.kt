package org.avmedia.gshockGoogleSync.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.avmedia.gshockGoogleSync.IScreenManager
import org.avmedia.gshockGoogleSync.core.events.ProgressEventsWatchEventBus
import org.avmedia.gshockGoogleSync.core.events.WatchEventBus
import org.avmedia.gshockGoogleSync.core.navigation.AppStateHolder
import org.avmedia.gshockGoogleSync.ui.common.IWatchFeatureManager
import org.avmedia.gshockGoogleSync.ui.common.WatchFeatureManager
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class FeatureModule {

    @Binds
    @Singleton
    abstract fun bindWatchFeatureManager(
        watchFeatureManager: WatchFeatureManager
    ): IWatchFeatureManager

    @Binds
    @Singleton
    abstract fun bindWatchEventBus(
        eventBus: ProgressEventsWatchEventBus
    ): WatchEventBus

    @Binds
    @Singleton
    abstract fun bindScreenManager(
        appStateHolder: AppStateHolder
    ): IScreenManager
}
