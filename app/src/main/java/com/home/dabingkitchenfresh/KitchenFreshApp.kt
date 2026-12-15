package com.home.dabingkitchenfresh

import android.app.Application
import android.content.Context
import com.home.dabingkitchenfresh.data.AppPrefs
import com.home.dabingkitchenfresh.data.AppUpdateEngine
import com.home.dabingkitchenfresh.data.DualRouteClient
import com.home.dabingkitchenfresh.data.FlavorOnDeviceRecognizerFactory
import com.home.dabingkitchenfresh.data.GeminiKitchenService
import com.home.dabingkitchenfresh.data.ImageStorage
import com.home.dabingkitchenfresh.data.KitchenAiCoordinator
import com.home.dabingkitchenfresh.data.KitchenRepository
import com.home.dabingkitchenfresh.data.NasSyncEngine
import com.home.dabingkitchenfresh.data.OnDeviceVegetableRecognizer
import com.home.dabingkitchenfresh.data.OpenAiCompatibleKitchenService
import com.home.dabingkitchenfresh.service.CookingSoundPlayer
import com.home.dabingkitchenfresh.service.KitchenTimerEngine
import com.home.dabingkitchenfresh.service.SuperIslandTimerNotifier

/**
 * 全局依赖注入容器（全 App 单例持有，确保生命周期内数据仓库、同步引擎、计时器与通知状态一致）。
 */
class AppContainer(context: Context) {
    private val appContext: Context = context.applicationContext

    val prefs: AppPrefs = AppPrefs(appContext)
    val imageStorage: ImageStorage = ImageStorage(appContext)
    val repository: KitchenRepository = KitchenRepository(appContext, imageStorage)
    val dualRouteClient: DualRouteClient = DualRouteClient(appContext, prefs)
    val syncEngine: NasSyncEngine = NasSyncEngine(prefs, imageStorage, repository, dualRouteClient)
    val updateEngine: AppUpdateEngine = AppUpdateEngine(appContext, dualRouteClient)

    val superIslandNotifier: SuperIslandTimerNotifier = SuperIslandTimerNotifier(appContext)
    val timerEngine: KitchenTimerEngine = KitchenTimerEngine(appContext, superIslandNotifier)
    val soundPlayer: CookingSoundPlayer = CookingSoundPlayer(appContext, prefs)
    val geminiService: GeminiKitchenService = GeminiKitchenService()
    val onDeviceRecognizer: OnDeviceVegetableRecognizer = FlavorOnDeviceRecognizerFactory.create(appContext)
    val openAiService: OpenAiCompatibleKitchenService = OpenAiCompatibleKitchenService(geminiService)
    val aiCoordinator: KitchenAiCoordinator = KitchenAiCoordinator(
        prefs = prefs,
        geminiService = geminiService,
        openAiService = openAiService,
        onDeviceRecognizer = onDeviceRecognizer
    )
}

/**
 * 「大饼鲜厨记」Android 应用入口。
 */
class KitchenFreshApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    companion object {
        /** 从任意 Context 安全获取全局 AppContainer */
        fun from(context: Context): AppContainer {
            return (context.applicationContext as KitchenFreshApp).container
        }
    }
}
