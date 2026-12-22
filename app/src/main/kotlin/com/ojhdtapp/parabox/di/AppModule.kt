package com.ojhdtapp.parabox.di

import MainRepositoryImpl
import android.app.Application
import android.content.Context
import com.google.android.gms.location.LocationServices
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.ojhdtapp.parabox.core.util.FileUtil
import com.ojhdtapp.parabox.core.util.LocationUtil
import com.ojhdtapp.parabox.core.util.NotificationUtil
import com.ojhdtapp.parabox.data.local.AppDatabase
import com.ojhdtapp.parabox.data.local.DatabaseBackup
import com.ojhdtapp.parabox.data.repository.ChatRepositoryImpl
import com.ojhdtapp.parabox.data.repository.ConnectionInfoRepositoryImpl
import com.ojhdtapp.parabox.data.repository.ContactRepositoryImpl
import com.ojhdtapp.parabox.data.repository.FavoriteRepositoryImpl
import com.ojhdtapp.parabox.data.repository.MessageRepositoryImpl
import com.ojhdtapp.parabox.domain.cloud.KtorCloudServiceImpl
import com.ojhdtapp.parabox.domain.repository.ChatRepository
import com.ojhdtapp.parabox.domain.repository.ConnectionInfoRepository
import com.ojhdtapp.parabox.domain.repository.ContactRepository
import com.ojhdtapp.parabox.domain.repository.FavoriteRepository
import com.ojhdtapp.parabox.domain.repository.MainRepository
import com.ojhdtapp.parabox.domain.repository.MessageRepository
import com.ojhdtapp.parabox.domain.service.automation.AutomationEngine
import com.ojhdtapp.parabox.domain.service.translation.MessageTranslationOrchestrator
import com.ojhdtapp.parabox.domain.service.extension.DataStoreExtensionTrustStore
import com.ojhdtapp.parabox.domain.service.extension.ExtensionDiscovery
import com.ojhdtapp.parabox.domain.service.extension.ExtensionManager
import com.ojhdtapp.parabox.domain.service.extension.ExtensionTrustStore
import com.ojhdtapp.parabox.domain.service.extension.transport.BinderExtensionTransport
import com.ojhdtapp.parabox.domain.service.extension.transport.CompositeExtensionTransport
import com.ojhdtapp.parabox.domain.service.extension.transport.ExtensionTransport
import com.ojhdtapp.parabox.domain.service.extension.transport.InProcessExtensionTransport
import com.ojhdtapp.parabox.domain.use_case.GetChat
import com.ojhdtapp.parabox.domain.use_case.GetContact
import com.ojhdtapp.parabox.domain.use_case.GetLocation
import com.ojhdtapp.parabox.domain.use_case.GetMessage
import com.ojhdtapp.parabox.domain.use_case.Query
import com.ojhdtapp.parabox.domain.use_case.UpdateChat
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxCloudService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideAppDatabase(app: Application): AppDatabase =
        DatabaseBackup.openDatabase(app)

    @Provides
    @Singleton
    fun provideRetrofit(): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://www.google.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideKtor(): HttpClient {
        return HttpClient(OkHttp) {
            install(HttpTimeout) {
                requestTimeoutMillis = 15000
                connectTimeoutMillis = 15000
                socketTimeoutMillis = 15000
            }
        }
    }

    @Provides
    @Singleton
    fun provideCloudService(
        @ApplicationContext applicationContext: Context,
        fileUtil: FileUtil,
        ktorClient: HttpClient
    ): ParaboxCloudService {
        return KtorCloudServiceImpl(applicationContext, fileUtil, ktorClient)
    }

    @Provides
    @Singleton
    fun provideGson(): Gson = GsonBuilder()
        .create()

    @Provides
    @Singleton
    fun provideExtensionTrustStore(
        @ApplicationContext applicationContext: Context,
    ): ExtensionTrustStore = DataStoreExtensionTrustStore(applicationContext)

    @Provides
    @Singleton
    fun provideExtensionTransport(
        @ApplicationContext applicationContext: Context,
    ): ExtensionTransport = CompositeExtensionTransport(
        inProcessTransport = InProcessExtensionTransport(),
        binderTransport = BinderExtensionTransport(applicationContext),
    )

    @Provides
    @Singleton
    fun provideExtensionDiscovery(
        @ApplicationContext applicationContext: Context,
        transport: ExtensionTransport,
        trustStore: ExtensionTrustStore,
    ): ExtensionDiscovery = ExtensionDiscovery(applicationContext, transport, trustStore)

    @Provides
    @Singleton
    fun provideExtensionManager(
        @ApplicationContext applicationContext: Context,
        mainRepository: MainRepository,
        connectionInfoRepository: ConnectionInfoRepository,
        notificationUtil: NotificationUtil,
        transport: ExtensionTransport,
        trustStore: ExtensionTrustStore,
        discovery: ExtensionDiscovery,
    ): ExtensionManager = ExtensionManager(
        context = applicationContext,
        mainRepository = mainRepository,
        connectionInfoRepository = connectionInfoRepository,
        notificationUtil = notificationUtil,
        transport = transport,
        trustStore = trustStore,
        discovery = discovery,
    )

    @Provides
    @Singleton
    fun provideLocationUtil(
        @ApplicationContext applicationContext: Context
    ): LocationUtil =
        LocationUtil(applicationContext, LocationServices.getFusedLocationProviderClient(applicationContext))

    @Provides
    @Singleton
    fun provideNotificationUtil(
        @ApplicationContext applicationContext: Context,
        database: AppDatabase
    ): NotificationUtil
        = NotificationUtil(applicationContext, database)

    @Provides
    @Singleton
    fun provideMainRepository(
        @ApplicationContext applicationContext: Context,
        database: AppDatabase,
        notificationUtil: NotificationUtil,
        automationEngine: AutomationEngine,
        translationOrchestrator: MessageTranslationOrchestrator,
        activeChatTracker: com.ojhdtapp.parabox.domain.service.ActiveChatTracker,
    ): MainRepository = MainRepositoryImpl(
        context = applicationContext,
        db = database,
        notificationUtil = notificationUtil,
        automationEngine = automationEngine,
        translationOrchestrator = translationOrchestrator,
        activeChatTracker = activeChatTracker,
    )

    @Provides
    @Singleton
    fun provideContactRepository(
        @ApplicationContext applicationContext: Context,
        database: AppDatabase
    ): ContactRepository = ContactRepositoryImpl(context = applicationContext, db = database)

    @Provides
    @Singleton
    fun provideChatRepository(
        @ApplicationContext applicationContext: Context,
        database: AppDatabase
    ): ChatRepository = ChatRepositoryImpl(context = applicationContext, db = database)

    @Provides
    @Singleton
    fun provideMessageRepository(
        @ApplicationContext applicationContext: Context,
        database: AppDatabase
    ): MessageRepository = MessageRepositoryImpl(context = applicationContext, db = database)

    @Provides
    @Singleton
    fun provideExtensionInfoRepository(
        @ApplicationContext applicationContext: Context,
        database: AppDatabase
    ): ConnectionInfoRepository = ConnectionInfoRepositoryImpl(context =  applicationContext, db = database)

    @Provides
    @Singleton
    fun provideGetChatUseCase(
        chatRepository: ChatRepository
    ): GetChat = GetChat(chatRepository)

    @Provides
    @Singleton
    fun provideGetMessageUseCase(
        messageRepository: MessageRepository
    ): GetMessage = GetMessage(messageRepository)

    @Provides
    @Singleton
    fun provideGetContactUseCase(
        contactRepository: ContactRepository
    ): GetContact = GetContact(contactRepository)

    @Provides
    @Singleton
    fun provideQueryUseCase(
        mainRepository: MainRepository,
        messageRepository: MessageRepository,
        contactRepository: ContactRepository,
        chatRepository: ChatRepository
    ): Query = Query(
        mainRepository, messageRepository, contactRepository, chatRepository
    )

    @Provides
    @Singleton
    fun provideUpdateChatUseCase(
        chatRepository: ChatRepository
    ): UpdateChat = UpdateChat(
        chatRepository
    )

    @Provides
    @Singleton
    fun provideGetLocationUseCase(
        locationUtil: LocationUtil
    ): GetLocation = GetLocation(locationUtil)

    @Provides
    @Singleton
    fun provideEntityExtractionEngine(): com.ojhdtapp.parabox.domain.service.entity_extraction.EntityExtractionEngine =
        com.ojhdtapp.parabox.domain.service.entity_extraction.EntityExtractionEngine()

    @Provides
    @Singleton
    fun provideFavoriteRepository(
        @ApplicationContext applicationContext: Context,
        database: AppDatabase,
    ): FavoriteRepository = FavoriteRepositoryImpl(
        context = applicationContext,
        db = database,
    )
}