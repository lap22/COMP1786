import com.android.build.gradle.LibraryExtension

allprojects {
    repositories {
        // Optional verified artifact cache for slow first-time engine downloads.
        val engineCache = System.getenv("CW_FLUTTER_ENGINE_CACHE")
        if (!engineCache.isNullOrBlank()) {
            maven {
                url = uri(engineCache)
                content {
                    includeGroup("io.flutter")
                    includeGroup("com.android.tools.external.com-intellij")
                    includeGroup("com.android.tools.external.org-jetbrains")
                }
            }
        }
        google()
        mavenCentral()
    }
}

val newBuildDir: Directory =
    rootProject.layout.buildDirectory
        .dir("../../build")
        .get()
rootProject.layout.buildDirectory.value(newBuildDir)

subprojects {
    val newSubprojectBuildDir: Directory = newBuildDir.dir(project.name)
    project.layout.buildDirectory.value(newSubprojectBuildDir)
}
// The JNI dependency uses Flutter's default NDK, which need not match the
// locally installed version. Compile its C sources with the same NDK as the app.
subprojects {
    afterEvaluate {
        extensions.findByType<LibraryExtension>()?.ndkVersion = "27.1.12297006"
    }
}

subprojects {
    project.evaluationDependsOn(":app")
}

tasks.register<Delete>("clean") {
    delete(rootProject.layout.buildDirectory)
}

