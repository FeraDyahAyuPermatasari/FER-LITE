plugins {
    alias(libs.plugins.android.application)
    // [MATERI P13 - ROOM] KSP untuk membuat kode Room secara otomatis
    id("com.google.devtools.ksp") version "2.3.10"
}

android {
    namespace = "com.example.fera_lite"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.feradyahayupermatasari"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    buildFeatures {
        viewBinding = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    // [MATERI P13 - ROOM] room-runtime, room-ktx (dukungan suspend/coroutine) dan room-compiler (ksp)
    val room_version = "2.8.5"
    implementation("androidx.room:room-runtime:$room_version")
    implementation("androidx.room:room-ktx:$room_version")
    ksp("androidx.room:room-compiler:$room_version")
    // [MATERI P11 - RECYCLERVIEW] daftar data memakai RecyclerView
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    // [MATERI P11 - TABLAYOUT & VIEWPAGER2] tab pada halaman Verifikasi
    implementation("androidx.viewpager2:viewpager2:1.1.0")
    // [MATERI P10 - GRIDLAYOUT] menu cepat di Beranda
    implementation("androidx.gridlayout:gridlayout:1.0.0")
    // [MATERI P10 - GLIDE] menampilkan gambar dari URL (foto profil admin)
    implementation("com.github.bumptech.glide:glide:4.16.0")
    // [MATERI P11 - DOTSINDICATOR] indikator halaman pada Onboarding
    implementation("com.tbuonomo:dotsindicator:5.1.0")
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
