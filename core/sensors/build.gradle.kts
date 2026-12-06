plugins {
  alias(libs.plugins.android.library)
}

android {
  namespace = "com.archak.tessera.core.sensors"
  compileSdk = 36
  defaultConfig { minSdk = 31 }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
}

kotlin {
  compilerOptions {
    jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
  }
}

dependencies {
  api(project(":core:model"))
  api(project(":core:data"))
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.palette.ktx)
  implementation(libs.kotlinx.coroutines.android)
  testImplementation(libs.junit)
}
