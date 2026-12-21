pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Puzzles"
include(":app")
include(":benchmark")
include(":core:engine")
include(":core:designsystem")
include(":core:board")
include(":core:ui")
include(":core:data")
include(":games:switches:engine")
include(":games:switches:ui")
include(":games:binary:engine")
include(":games:binary:ui")
include(":games:stars:engine")
include(":games:stars:ui")
include(":games:freecell:engine")
include(":games:freecell:ui")
include(":games:codebreaker:engine")
include(":games:codebreaker:ui")
include(":games:killer:engine")
include(":games:killer:ui")
include(":games:solitaire:engine")
include(":games:solitaire:ui")
include(":games:pixel:engine")
include(":games:pixel:ui")
include(":games:sudoku:engine")
include(":games:sudoku:ui")
include(":games:mines:engine")
include(":games:mines:ui")
include(":games:merge:engine")
include(":games:merge:ui")
include(":feature:hub")
include(":feature:settings")
include(":feature:stats")
