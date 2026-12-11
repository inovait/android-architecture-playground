import com.android.build.api.dsl.LibraryAndroidResources
import com.android.build.gradle.internal.tasks.factory.dependsOn
import com.android.build.gradle.tasks.asJavaVersion
import dev.detekt.gradle.extensions.DetektExtension
import jacoco.setupJacocoMergingAndroid
import org.gradle.accessors.dm.LibrariesForLibs
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension
import util.commonAndroid
import util.commonAndroidComponents


// Common config for all Android modules that excludes the kotlin configuration, so it can also be used in bare resource modules.

val libs = the<LibrariesForLibs>()

val customConfig = extensions.create<CustomBuildConfiguration>("custom")

commonAndroid {
   // Use default namespace for no resources, modules that use resources must override this
   // Add a unique suffix to every module to stop AGP from complaining about "is used in multiple modules"
   // Workaround for the https://issuetracker.google.com/issues/332947919
   val uniqueNamespaceSuffix = path.removePrefix(":").replace(':', '.').replace("-", "")
   namespace = "si.inova.androidarchitectureplayground.noresources.$uniqueNamespaceSuffix"

   compileSdk {
      version = release(37) {
         minorApiLevel = 2
      }
   }

   defaultConfig.apply {
      minSdk = 24

      testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
   }

   packaging.apply {
      resources.apply {
         excludes += "/META-INF/*"
      }
   }

   buildFeatures.apply {
      buildConfig = false
      resValues = false
      shaders = false
   }

   val androidResources = androidResources
   if (androidResources is LibraryAndroidResources) {
      androidResources.enable = false
   }
}

// Even empty android test tasks take a while to execute. Disable all of them by default.
@Suppress("ComplexCondition") // It is just a properly commented list of tasks
tasks.configureEach {
   if (!customConfig.enableEmulatorTests.getOrElse(false) &&
      name.contains("AndroidTest", ignoreCase = true) &&
      !javaClass.name.startsWith("com.autonomousapps") && // https://github.com/autonomousapps/dependency-analysis-gradle-plugin/issues/945
      !name.contains("Lint", ignoreCase = true) // Android lint does not like disabling their tasks
   ) {
      enabled = false
   }
}
