plugins {
    id("com.android.application") version "9.2.0" apply false
    id("com.android.library") version "9.2.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10" apply false
}

// Align the source module's independent test/runtime classpaths with Launcher's
// existing reviewed Activity family. Preserve upstream source files unchanged.
project(":gc-ui-compose") {
    plugins.withId("com.android.library") {
        dependencies {
            constraints {
                for (artifact in listOf("activity", "activity-ktx", "activity-compose")) {
                    add("implementation", "androidx.activity:$artifact:1.12.3") {
                        because("Match the Activity family already selected by Launcher")
                    }
                }
            }
        }
    }
}
