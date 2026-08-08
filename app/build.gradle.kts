plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "araiza.david.tuinventariomovil"
    compileSdk = 36

    defaultConfig {
        applicationId = "araiza.david.tuinventariomovil"
        minSdk = 24
        targetSdk = 36
        // versionCode es el contador interno que Google Play exige que siempre
        // suba; versionName es lo que se ve en Ajustes y en la ficha de la app.
        versionCode = 4
        versionName = "3.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        javaCompileOptions {
            annotationProcessorOptions {
                // Room deja aqui el esquema de cada version: tenerlo versionado
                // permite ver en el diff si un cambio de entidad rompe la base
                // que ya esta instalada en los moviles.
                arguments["room.schemaLocation"] = "$projectDir/schemas"
            }
        }

        // Direccion del backend. Antes estaba duplicada en Config.java y en
        // RetrofitClient con valores distintos; esta es la unica fuente y se puede
        // sobrescribir por buildType sin tocar el codigo.
        buildConfigField(
            "String",
            "API_BASE_URL",
            "\"https://w6p6dhs9-7080.usw3.devtunnels.ms/\""
        )
    }

    buildFeatures {
        buildConfig = true
        viewBinding = true
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources.excludes += setOf("META-INF/*.kotlin_module", "META-INF/DEPENDENCIES")
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.recyclerview)
    implementation(libs.core.ktx)
    implementation(libs.swiperefreshlayout)

    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)
    implementation(libs.lifecycle.runtime)

    implementation(libs.retrofit)
    implementation(libs.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)

    implementation(libs.glide)
    implementation(libs.glide.okhttp)
    annotationProcessor(libs.glide.compiler)

    implementation(libs.room.runtime)
    annotationProcessor(libs.room.compiler)

    implementation(libs.core.splashscreen)
    implementation(libs.work.runtime)

    implementation(libs.exifinterface)
    implementation(libs.zxing.embedded)

    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}
