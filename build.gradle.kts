// Top-level build file
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    id("com.google.gms.google-services") version "4.6.0" apply false
    id("com.chaquo.python") version "17.2.0" apply false
}
