plugins {
  alias(libs.plugins.android.library)
  alias(libs.plugins.compose.compiler)
}

android {
  namespace = "com.archak.tessera.core.renderer"
  compileSdk = 36
  defaultConfig { minSdk = 31 }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures { compose = true }
}

kotlin {
  compilerOptions {
    jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
  }
}

dependencies {
  api(project(":core:model"))
  api(project(":core:designsystem"))
  api(project(":core:blueprint"))
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.graphics.shapes)
  implementation(libs.kotlinx.coroutines.android)
  testImplementation(libs.junit)
}
