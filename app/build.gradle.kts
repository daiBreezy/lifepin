import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// ค่า signing อ่านจากไฟล์ที่อยู่นอก repo (LIFEPIN_KEYSTORE_PROPS) หรือ keystore.properties ที่รากโปรเจกต์
// หรือจาก environment variable (ใช้ใน GitHub Actions) ห้าม commit ตัวกุญแจหรือรหัสผ่าน
val keystoreProps = Properties().apply {
    val path = System.getenv("LIFEPIN_KEYSTORE_PROPS")
    val file = if (path != null) File(path) else rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun signingValue(prop: String, env: String): String? =
    keystoreProps.getProperty(prop) ?: System.getenv(env)

android {
    namespace = "app.lifepin"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.lifepin"
        minSdk = 26
        targetSdk = 35
        // Actions ส่งเลข run มาเป็น versionCode เพื่อให้ติดตั้งทับเวอร์ชันเก่าได้เสมอ
        versionCode = System.getenv("LIFEPIN_VERSION_CODE")?.toIntOrNull() ?: 1
        versionName = System.getenv("LIFEPIN_VERSION_NAME") ?: "0.2.0-dev"
    }

    signingConfigs {
        create("release") {
            val storePath = signingValue("storeFile", "LIFEPIN_KEYSTORE_FILE")
            if (storePath != null) {
                storeFile = file(storePath)
                storePassword = signingValue("storePassword", "LIFEPIN_KEYSTORE_PASSWORD")
                keyAlias = signingValue("keyAlias", "LIFEPIN_KEY_ALIAS")
                keyPassword = signingValue("keyPassword", "LIFEPIN_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release").takeIf { it.storeFile != null }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)

    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.datastore.preferences)

    // อ่านตัวอักษรบนป้ายที่จอดรถในเครื่อง (โมเดลติดมากับแอป ไม่ต้องใช้เน็ต)
    implementation(libs.mlkit.text.recognition)

    // หน้ากล้องในแอป (ถ่ายป้าย + ปุ่มเลือกรูปจากเครื่องในหน้าเดียว)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
