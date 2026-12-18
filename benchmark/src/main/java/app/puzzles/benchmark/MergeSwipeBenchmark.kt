package app.puzzles.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import org.junit.Rule
import org.junit.Test

/**
 * Frame time of Merge slide and merge animations on the real board. Judge from FrameTimeline jank_type in the trace.
 * Run it at animation scales 0.5, 1 and 2 (`adb shell settings put global animator_duration_scale <n>`).
 */
class MergeSwipeBenchmark {
    @get:Rule val rule = MacrobenchmarkRule()

    @Test fun swipes() = rule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(),
        startupMode = StartupMode.WARM,
        iterations = 5,
        setupBlock = { pressHome(); startActivityAndWait(); device.openMerge() },
    ) { device.mergeSwipes() }
}
