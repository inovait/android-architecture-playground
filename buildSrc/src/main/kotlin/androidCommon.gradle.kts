import com.android.build.api.dsl.LibraryAndroidResources
import com.android.build.gradle.internal.tasks.factory.dependsOn
import com.android.build.gradle.tasks.asJavaVersion
import dev.detekt.gradle.extensions.DetektExtension
import jacoco.setupJacocoMergingAndroid
import org.gradle.accessors.dm.LibrariesForLibs
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension
import util.commonAndroid
import util.commonAndroidComponents

val libs = the<LibrariesForLibs>()

plugins {
   id("allModulesCommons")
   id("androidBare")
   id("org.gradle.android.cache-fix")
}

commonAndroid {
   compileOptions.apply {
      isCoreLibraryDesugaringEnabled = true
   }

   defaultConfig.apply {
      testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
   }

   testOptions.apply {
      unitTests.all {
         it.useJUnitPlatform()

         // Better test output
         it.systemProperty("kotest.assertions.collection.print.size", "300")
         it.systemProperty("kotest.assertions.collection.enumerate.size", "300")
      }
   }

   compileOptions.apply {
      // Android still creates java tasks, even with 100% Kotlin.
      // Ensure that target compatiblity is equal to kotlin's jvmToolchain
      lateinit var javaVersion: JavaVersion
      project.the<KotlinAndroidProjectExtension>().jvmToolchain { javaVersion = this.languageVersion.get().asJavaVersion() }

      targetCompatibility = javaVersion
   }

   buildTypes.apply {
      getByName("debug") {
         testCoverage.apply {
            jacocoVersion = libs.versions.jacoco.get()
         }

         enableUnitTestCoverage = true
         enableAndroidTestCoverage = true
      }
   }
}

project.setupJacocoMergingAndroid()

dependencies {
   add("coreLibraryDesugaring", libs.desugarJdkLibs)
   add("detektPlugins", project(":detekt"))

   if (configurations.findByName("androidTestImplementation") != null) {
      add("androidTestImplementation", libs.kotest.assertions)
   }
}

configure<DetektExtension> {
   config.from("$rootDir/config/detekt-android.yml")
}

val runDebugDetektTask = tasks.register("runDebugDetekt")

commonAndroidComponents {
   onVariants { variant ->
      // For variants, you can add extra filters, such as
      // && (variant.productFlavors.isEmpty() || variant.productFlavors.contains("version" to "develop"))
      if (variant.buildType == "debug") {

         if (!pluginManager.hasPlugin("com.android.test")) {
            runDebugDetektTask.dependsOn(variant.computeTaskName("detekt", "UnitTest"))
            runDebugDetektTask.dependsOn(variant.computeTaskName("detekt", "AndroidTest"))
         }
         runDebugDetektTask.dependsOn("detekt${variant.name.replaceFirstChar { it.uppercaseChar() }}")
      }
   }
}
