package app.picgather

import android.app.Application

class PicGatherApplication : Application() {
    val dependencies: AppDependencies by lazy { AppDependencies(this) }
}
