import java.util.Properties

plugins { id("com.android.application"); kotlin("android"); id("com.google.devtools.ksp") }
val appVersion = Properties().apply { rootProject.file("version.properties").inputStream().use { load(it) } }
val releaseName = appVersion.getProperty("versionName")
val releaseCode = appVersion.getProperty("versionCode").toInt()
require(releaseName.matches(Regex("[1-9][0-9]*\\.[0-9]+\\.[0-9]+")) && releaseCode > 1) { "Define una versión y un versionCode crecientes en version.properties" }
val permanentSigning = !System.getenv("ANDROID_KEYSTORE_PATH").isNullOrBlank()
if (permanentSigning) {
    listOf("ANDROID_KEYSTORE_PASSWORD", "ANDROID_KEY_ALIAS", "ANDROID_KEY_PASSWORD").forEach {
        require(!System.getenv(it).isNullOrBlank()) { "Falta la configuración de firma: $it" }
    }
}
android {
    namespace = "com.restaurantpro"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.restaurantpro.android"
        minSdk = 26
        targetSdk = 35
        versionCode = releaseCode
        versionName = releaseName
        testApplicationId = "com.restaurantpro.android.test"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    signingConfigs {
        if (permanentSigning) create("production") {
            storeFile = file(System.getenv("ANDROID_KEYSTORE_PATH"))
            storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("ANDROID_KEY_ALIAS")
            keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
        }
    }
    buildTypes { release {
        isMinifyEnabled = false
        signingConfig = signingConfigs.findByName("production")
    } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.15" }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}
ksp { arg("room.schemaLocation", "$projectDir/schemas") }
dependencies {
    implementation(project(":core"))
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.room:room-testing:2.6.1")
    androidTestImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    androidTestImplementation("androidx.test:rules:1.6.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.12.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}

// AGP keeps internal output names; only these named, verified files are distributed.
tasks.register<Sync>("stageNamedApks") {
    dependsOn("assembleDebug", "assembleRelease")
    into(layout.buildDirectory.dir("distributions"))
    from(layout.buildDirectory.dir("outputs/apk/debug")) {
        include("*.apk")
        rename { "RestaurantPro-Movil-v$releaseName-Pruebas.apk" }
    }
    from(layout.buildDirectory.dir("outputs/apk/release")) {
        include("*.apk")
        rename { "RestaurantPro-Movil-v$releaseName${if (permanentSigning) "-Oficial" else "-SinFirmar"}.apk" }
    }
}
